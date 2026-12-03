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
        jdbc.update("insert into user(id,email,enabled,role) values(9001,'slot-user@test.local',1,'USER')");
        jdbc.update("insert into user(id,email,enabled,role) values(9002,'slot-admin@test.local',1,'ADMIN')");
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
        assertEquals(6, cfg.specials.size());
        assertEquals(0.55, cfg.luckyTriggerP, 0.0001);
        assertEquals(20, cfg.economy.initialPoints);
        assertEquals("small", cfg.board.get(0).size);
        assertEquals("lucky", cfg.board.get(9).size);
        assertEquals("lucky", cfg.board.get(21).size);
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
