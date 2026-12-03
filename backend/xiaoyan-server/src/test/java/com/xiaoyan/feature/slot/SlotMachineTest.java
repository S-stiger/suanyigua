package com.xiaoyan;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyan.feature.auth.TokenService;
import com.xiaoyan.feature.auth.TokenStore;
import com.xiaoyan.feature.slot.config.SlotConfig;
import com.xiaoyan.feature.slot.config.SlotConfigService;
import com.xiaoyan.feature.slot.engine.SlotEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SlotMachineTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private TokenStore tokenStore;
    @Autowired
    private SlotConfigService configService;

    private String userToken;
    private String adminToken;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        // TokenStore.issue 依赖 user 记录存在：先建两个测试用户
        jdbc.update("delete from user where id in (9001,9002)");
        jdbc.update("insert into user(id,email,enabled,role,name) values(9001,'slot-user@test.local',1,'USER','Zhang')");
        jdbc.update("insert into user(id,email,enabled,role,name) values(9002,'slot-admin@test.local',1,'ADMIN','Wang')");
        userToken = "Bearer " + tokenService.create(9001L);
        tokenStore.issue(9001L, userToken.substring(7));
        adminToken = "Bearer " + tokenService.create(9002L);
        tokenStore.issue(9002L, adminToken.substring(7));
    }

    @Test
    void defaultConfigIsValid() {
        SlotConfig cfg = configService.current();
        assertEquals(24, cfg.board.size());
        assertEquals(8, cfg.odds.size());
        assertEquals(7, cfg.specials.size());
        SlotConfig.Special eaten = cfg.specials.stream()
                .filter((s) -> "eaten".equals(s.id)).findFirst()
                .orElseThrow(() -> new AssertionError("缺少被吃掉结果"));
        assertEquals(80, eaten.weight);
        assertEquals(0, eaten.mult);
        assertEquals(20, cfg.economy.initialPoints);
        assertEquals("small", cfg.board.get(0).size);
        assertEquals("lucky", cfg.board.get(9).size);
        assertEquals("lucky", cfg.board.get(21).size);
        assertEquals(100, cfg.board.get(0).hitWeight);
    }

    @Test
    void legacyConfigWithRemovedFieldsStillParses() throws Exception {
        // 老库配置可能残留已删除的 maxBetPerSpin，且没有新增的 winP；两者都必须兼容
        String legacy = SlotConfigService.DEFAULT_JSON
                .replace("\"winP\":0.5,", "")
                .replace("\"initialPoints\":20", "\"initialPoints\":20,\"maxBetPerSpin\":500");
        SlotConfig cfg = json.readValue(legacy, SlotConfig.class);
        assertEquals(20, cfg.economy.initialPoints);
        assertEquals(0.5, cfg.doubleRule.winP, 0.0001);
        assertEquals(24, cfg.board.size());
    }

    @Test
    void cellHitWeightsDecideStopIndex() throws Exception {
        // 老配置 JSON 没有 hitWeight 字段时应按默认权重 100 处理
        String legacy = "{\"sym\":\"apple\",\"size\":\"small\"}";
        assertEquals(100, json.readValue(legacy, SlotConfig.Cell.class).hitWeight);

        SlotConfig cfg = json.readValue(SlotConfigService.DEFAULT_JSON, SlotConfig.class);
        int target = 7;
        for (int i = 0; i < cfg.board.size(); i++) {
            cfg.board.get(i).hitWeight = (i == target ? 1000 : 0);
        }
        Map<String, Integer> bets = new HashMap<>();
        bets.put("apple", 1);
        for (int i = 0; i < 300; i++) {
            SlotEngine.SpinOutcome out = SlotEngine.spin(cfg, bets);
            assertEquals(target, out.rounds.get(0).stopIndex);
        }
    }

    @Test
    void configRejectsZeroHitWeights() throws Exception {
        SlotConfig cfg = json.readValue(SlotConfigService.DEFAULT_JSON, SlotConfig.class);
        for (SlotConfig.Cell cell : cfg.board) {
            cell.hitWeight = 0;
        }
        mockMvc.perform(put("/api/laohuji/config")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void configRequiresAdminAndTakesEffectImmediately() throws Exception {
        SlotConfig cfg = configService.current();
        cfg.economy.initialPoints = 4321;

        // 普通用户改配置被拒
        mockMvc.perform(put("/api/laohuji/config")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));

        // 管理员改配置成功
        MvcResult result = mockMvc.perform(put("/api/laohuji/config")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.economy.initialPoints").value(4321))
                .andReturn();
        assertEquals(4321, configService.current().economy.initialPoints);

        // 还原默认，避免影响其他测试
        mockMvc.perform(post("/api/laohuji/config/reset").header("Authorization", adminToken));
        assertEquals(20, configService.current().economy.initialPoints);
    }

    @Test
    void spinIsIdempotentAndDeductsOnce() throws Exception {
        jdbc.update("delete from laohuji where user_id=9001");
        jdbc.update("insert into laohuji(user_id,points) values(9001,1000)");
        String body = "{\"clientId\":\"idem-spin-1\",\"bets\":{\"apple\":5}}";
        String first = null;
        for (int i = 0; i < 2; i++) {
            String response = mockMvc.perform(post("/api/laohuji/spin")
                    .header("Authorization", userToken)
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(0))
                    .andExpect(jsonPath("$.data.rounds.length()").value(
                            org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                    .andReturn().getResponse().getContentAsString();
            if (i == 0) {
                first = response;
            } else {
                // 幂等：两次响应完全一致（含停格与派彩），没有二次扣分
                assertEquals(json.readTree(first), json.readTree(response));
            }
        }
        Integer points = jdbc.queryForObject(
                "select points from laohuji where user_id=9001", Integer.class);
        assertTrue(points <= 1000, "积分不应异常增长");
    }

    @Test
    void engineOddsAndLuckyBranches() {
        SlotConfig cfg = configService.current();
        Map<String, Integer> bets = new HashMap<>();
        bets.put("apple", 3);
        bets.put("seven", 2);

        // 大样本下：命中各符号时基础赔率与配置一致；幸运格有触发和被吃两种
        int luckySeen = 0, hitSeen = 0, eatSeen = 0, ordinarySeen = 0;
        for (int i = 0; i < 20000; i++) {
            SlotEngine.SpinOutcome out = SlotEngine.spin(cfg, bets);
            SlotEngine.Round r = out.rounds.get(0);
            if ("lucky".equals(r.size)) {
                luckySeen++;
                if (r.luckyHit) {
                    hitSeen++;
                    assertNotNull(r.special);
                    assertTrue(r.specialWin > 0);
                } else {
                    eatSeen++;
                    assertEquals(0, r.roundWin);
                }
            } else {
                ordinarySeen++;
                SlotConfig.Odds odds = cfg.odds.get(r.stopSymbol);
                int expected = "big".equals(r.size) ? odds.big : odds.small;
                assertEquals(expected, (int) r.odds);
                assertEquals(expected * r.bet, r.baseWin);
            }
        }
        assertTrue(luckySeen > 500, "幸运格应能被抽到");
        assertTrue(hitSeen > 100 && eatSeen > 100, "幸运格触发与被吃都应出现");
        assertTrue(ordinarySeen > 15000);
    }

    @Test
    void luckyEatIsWeightedSpecialOutcome() throws Exception {
        SlotConfig cfg = json.readValue(SlotConfigService.DEFAULT_JSON, SlotConfig.class);
        // 只让两个幸运格可被抽中，确保每轮都走幸运格分支
        for (SlotConfig.Cell cell : cfg.board) {
            cell.hitWeight = "lucky".equals(cell.size) ? 100 : 0;
        }
        Map<String, Integer> bets = new HashMap<>();
        bets.put("apple", 5);

        // 1) 只有「被吃掉」有权重：幸运格必定无奖
        for (SlotConfig.Special s : cfg.specials) {
            s.weight = "eaten".equals(s.id) ? 1 : 0;
        }
        for (int i = 0; i < 200; i++) {
            SlotEngine.Round r = SlotEngine.spin(cfg, bets).rounds.get(0);
            assertEquals("lucky", r.size);
            assertNull(r.special);
            assertEquals(0, r.roundWin);
        }

        // 2) 去掉「被吃掉」、只留小三元：幸运格必定中奖
        for (SlotConfig.Special s : cfg.specials) {
            s.weight = "smallThree".equals(s.id) ? 1 : 0;
        }
        for (int i = 0; i < 200; i++) {
            SlotEngine.Round r = SlotEngine.spin(cfg, bets).rounds.get(0);
            assertEquals("smallThree", r.special);
            assertEquals(5 * 15, r.specialWin);
            assertTrue(r.luckyHit);
        }

        // 3) 全部等权重：两种结果都应按权重出现
        for (SlotConfig.Special s : cfg.specials) {
            s.weight = 1;
        }
        int eaten = 0, prize = 0;
        for (int i = 0; i < 4000; i++) {
            SlotEngine.Round r = SlotEngine.spin(cfg, bets).rounds.get(0);
            if (r.special == null) eaten++; else prize++;
        }
        assertTrue(eaten > 500 && prize > 500,
                "按权重抽取时中奖与被吃掉都应出现，实际 eaten=" + eaten + " prize=" + prize);
    }

    @Test
    void legacyLuckyTriggerPMigratesIntoEatenWeight() throws Exception {
        // 老配置：没有 eaten 结果，仅有 luckyTriggerP=0.8
        String legacy = SlotConfigService.DEFAULT_JSON
                .replace(",{\"id\":\"eaten\",\"name\":\"被吃掉\",\"weight\":80,\"mult\":0,\"cells\":\"\"}", "");
        legacy = legacy.replace("\"specials\":[", "\"luckyTriggerP\":0.8,\"specials\":[");
        try {
            jdbc.update("update slot_config set config_json=? where name='default'", legacy);
            configService.init(); // 触发启动迁移
            SlotConfig cfg = configService.current();
            SlotConfig.Special eaten = cfg.specials.stream()
                    .filter((s) -> "eaten".equals(s.id)).findFirst()
                    .orElseThrow(() -> new AssertionError("迁移后应补上被吃掉结果"));
            assertEquals(0, eaten.mult);
            // 旧中奖权重合计 97，p=0.8 → 被吃掉权重约 97 * 0.2 / 0.8 ≈ 24
            assertTrue(eaten.weight >= 20 && eaten.weight <= 28,
                    "权重应按旧触发概率换算，实际 " + eaten.weight);
            assertFalse(json.readTree(json.writeValueAsString(cfg)).has("luckyTriggerP"));
        } finally {
            mockMvc.perform(post("/api/laohuji/config/reset").header("Authorization", adminToken));
        }
    }

    @Test
    void freeSpinWinsAreIncludedInDoubleBase() {
        SlotConfig cfg = configService.current();
        double oldP = cfg.freeSpin.p;
        java.util.List<SlotConfig.FreeCount> oldTimes = cfg.freeSpin.times;
        try {
            // 固定必送 2 次灯：付费轮 + 2 个免费轮的派彩应全部进入比倍本金
            cfg.freeSpin.p = 1.0;
            cfg.freeSpin.times = new java.util.ArrayList<>();
            cfg.freeSpin.times.add(new SlotConfig.FreeCount(2, 1));
            Map<String, Integer> bets = new HashMap<>();
            bets.put("apple", 3);

            SlotEngine.SpinOutcome out = null;
            for (int i = 0; i < 200; i++) {
                out = SlotEngine.spin(cfg, bets);
                if (out.doubleBase > 0) break;
            }
            assertEquals(3, out.rounds.size());
            assertEquals(2, out.freeSpins);
            assertTrue(out.doubleBase > 0, "应能抽到有派彩的组合");

            int sum = 0;
            for (SlotEngine.Round r : out.rounds) sum += r.roundWin;
            assertEquals(sum, out.doubleBase, "比倍本金应包含付费轮与送灯轮的全部收益");
            assertEquals(out.doubleBase, out.reward);
            assertEquals(out.doubleBase > 0, out.canDouble);
        } finally {
            cfg.freeSpin.p = oldP;
            cfg.freeSpin.times = oldTimes;
        }
    }

    @Test
    void doubleNumberMatchesGuessResult() {
        SlotConfig cfg = configService.current();
        for (int i = 0; i < 1000; i++) {
            int n = SlotEngine.doubleNumber(cfg);
            assertTrue(n >= 1 && n <= 12);
            assertTrue(SlotEngine.doubleWin(cfg, n, "small") == (n <= 6));
            assertTrue(SlotEngine.doubleWin(cfg, n, "big") == (n >= 7));
        }
    }

    @Test
    void doubleWinProbabilityFollowsConfig() {
        SlotConfig cfg = configService.current();
        cfg.doubleRule.winP = 0.8;
        int win = 0;
        int rounds = 20000;
        for (int i = 0; i < rounds; i++) {
            int n = SlotEngine.doubleNumber(cfg, "small");
            assertTrue(n >= 1 && n <= 12);
            // 数字与判定同源：无论概率如何，出的数字必须与 doubleWin 一致
            assertTrue(SlotEngine.doubleWin(cfg, n, "small") == (n <= 6));
            assertTrue(SlotEngine.doubleWin(cfg, n, "big") == (n >= 7));
            if (SlotEngine.doubleWin(cfg, n, "small")) win++;
        }
        double rate = (double) win / rounds;
        assertTrue(rate > 0.77 && rate < 0.83,
                "winP=0.8 时猜中率应接近 0.8，实际 " + rate);

        cfg.doubleRule.winP = 0.2;
        win = 0;
        for (int i = 0; i < rounds; i++) {
            if (SlotEngine.doubleWin(cfg, SlotEngine.doubleNumber(cfg, "big"), "big")) win++;
        }
        rate = (double) win / rounds;
        assertTrue(rate > 0.17 && rate < 0.23,
                "winP=0.2 时猜中率应接近 0.2，实际 " + rate);
    }

    @Test
    void leaderboardIsVisibleToAllUsers() throws Exception {
        jdbc.update("delete from laohuji where user_id in (9001,9002)");
        jdbc.update("insert into laohuji(user_id,points) values(9001,300)");
        jdbc.update("insert into laohuji(user_id,points) values(9002,900)");

        String body = mockMvc.perform(get("/api/laohuji/leaderboard")
                        .header("Authorization", userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode data = json.readTree(body).path("data");
        assertEquals("Zhang", data.path("me").path("name").asText());
        boolean sawZhang = false, sawWang = false;
        int previous = Integer.MAX_VALUE;
        for (com.fasterxml.jackson.databind.JsonNode item : data.path("list")) {
            int points = item.path("points").asInt();
            assertTrue(points <= previous, "排行榜必须按积分降序");
            previous = points;
            String name = item.path("name").asText();
            if ("Zhang".equals(name)) sawZhang = true;
            if ("Wang".equals(name)) sawWang = true;
        }
        assertTrue(sawZhang && sawWang, "排行榜应包含全部用户，不限于管理员");
    }

    @Test
    void reliefAndConfigEndpoints() throws Exception {
        int points = configService.current().economy.initialPoints;
        jdbc.update("delete from laohuji where user_id=9001");
        jdbc.update("insert into laohuji(user_id,points) values(9001,0)");
        mockMvc.perform(post("/api/laohuji/relief")
                .header("Authorization", userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.granted").value(500));

        mockMvc.perform(get("/api/laohuji/config").header("Authorization", userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.board.length()").value(24));

        assertTrue(points > 0);
    }
}
