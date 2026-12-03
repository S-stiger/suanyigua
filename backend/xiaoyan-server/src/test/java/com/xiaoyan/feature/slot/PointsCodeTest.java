package com.xiaoyan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyan.feature.auth.TokenService;
import com.xiaoyan.feature.auth.TokenStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
class PointsCodeTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private TokenStore tokenStore;
    @Autowired
    private JdbcTemplate jdbc;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from points_code where created_by in (9101,9102)");
        jdbc.update("delete from user where id in (9101,9102)");
        jdbc.update("insert into user(id,email,enabled,role) values(9101,'code-user@test.local',1,'USER')");
        jdbc.update("insert into user(id,email,enabled,role) values(9102,'code-admin@test.local',1,'ADMIN')");
        jdbc.update("delete from laohuji where user_id=9101");
        jdbc.update("insert into laohuji(user_id,points) values(9101,7)");
        userToken = "Bearer " + tokenService.create(9101L);
        tokenStore.issue(9101L, userToken.substring(7));
        adminToken = "Bearer " + tokenService.create(9102L);
        tokenStore.issue(9102L, adminToken.substring(7));
    }

    @Test
    void generateListAndRedeemOnce() throws Exception {
        // 普通用户不能生成，也不能查看兑换码列表
        JsonNode forbidden = call(post("/api/laohuji/codes")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"points\":88}"));
        assertEquals(403, forbidden.path("code").asInt());
        assertEquals(403, call(get("/api/laohuji/codes").header("Authorization", userToken))
                .path("code").asInt());

        JsonNode created = call(post("/api/laohuji/codes")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"points\":88}"));
        assertEquals(0, created.path("code").asInt());
        String code = created.path("data").path("code").asText();
        assertTrue(code.matches("SYG-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}"));
        assertEquals(88, created.path("data").path("points").asInt());

        // 用户兑换：大小写/空格容错，积分一次入账
        JsonNode redeemed = call(post("/api/laohuji/codes/redeem")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Collections.singletonMap(
                        "code", " " + code.toLowerCase() + " "))));
        assertEquals(0, redeemed.path("code").asInt());
        assertEquals(88, redeemed.path("data").path("granted").asInt());
        assertEquals(95, redeemed.path("data").path("points").asInt());
        Integer dbPoints = jdbc.queryForObject("select points from laohuji where user_id=9101", Integer.class);
        assertEquals(95, dbPoints);

        // 同一兑换码二次兑换被拒，积分不变
        JsonNode again = call(post("/api/laohuji/codes/redeem")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Collections.singletonMap("code", code))));
        assertTrue(again.path("code").asInt() != 0);
        assertEquals(95, jdbc.queryForObject("select points from laohuji where user_id=9101", Integer.class));

        // 不存在的兑换码被拒
        JsonNode missing = call(post("/api/laohuji/codes/redeem")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"SYG-AAAA-AAAA-AAAA\"}"));
        assertTrue(missing.path("code").asInt() != 0);

        JsonNode list = call(get("/api/laohuji/codes").header("Authorization", adminToken));
        assertEquals(0, list.path("code").asInt());
        assertEquals(1, list.path("data").size());
        assertTrue(list.path("data").get(0).path("used").asBoolean());
        assertEquals(9101, list.path("data").get(0).path("usedBy").asInt());
    }

    private JsonNode call(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder)
            throws Exception {
        MvcResult result = mockMvc.perform(builder).andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }
}
