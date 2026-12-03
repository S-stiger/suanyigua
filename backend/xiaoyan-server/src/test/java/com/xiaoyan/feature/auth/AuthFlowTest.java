package com.xiaoyan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyan.feature.auth.TokenService;
import com.xiaoyan.feature.auth.TokenStore;
import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.feature.auth.user.entity.SysUser;
import com.xiaoyan.feature.auth.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private CacheStore cache;

    @Autowired
    private UserMapper userMapper;

    @Test
    void fullFlow() throws Exception {
        String email = "flow@example.com";

        // 未注册的邮箱：登录弹窗据此显示名称输入
        JsonNode before = json(get("/api/auth/check-email?email=" + email));
        assertEquals0(before);
        assertTrue(!before.path("data").path("registered").asBoolean());

        JsonNode codeResult = json(post("/api/auth/code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"));
        assertEquals0(codeResult);
        String devCode = codeResult.path("data").path("devCode").asText();
        assertTrue(devCode.matches("\\d{6}"));

        JsonNode wrong = json(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"code\":\"000000\"}"));
        assertTrue(wrong.path("code").asInt() != 0);

        JsonNode login = json(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"code\":\"" + devCode + "\",\"name\":\"Test User\"}"));
        assertEquals0(login);
        assertEquals("Test User", login.path("data").path("name").asText());
        String token = login.path("data").path("token").asText();
        assertTrue(token.length() > 20);

        // 注册后再次查询：老用户无需再填名称
        JsonNode after = json(get("/api/auth/check-email?email=" + email));
        assertEquals0(after);
        assertTrue(after.path("data").path("registered").asBoolean());

        // token 已持久化到 user 表
        SysUser stored = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, email));
        assertTrue(token.equals(stored.getToken()));
        assertTrue(stored.getTokenExpireAt() != null);

        // 模拟项目重启：清空缓存后从数据库加载，登录态仍然有效
        cache.clear();
        tokenStore.loadFromDatabase();
        JsonNode afterReload = json(get("/api/auth/me").header("Authorization", "Bearer " + token));
        assertEquals0(afterReload);

        // 缓存意外丢失时回查数据库并自动回填
        cache.clear();
        JsonNode afterCacheMiss = json(get("/api/auth/me").header("Authorization", "Bearer " + token));
        assertEquals0(afterCacheMiss);

        JsonNode me = json(get("/api/auth/me").header("Authorization", "Bearer " + token));
        assertEquals0(me);
        assertTrue(me.path("data").path("email").asText().equals(email));
        assertEquals("Test User", me.path("data").path("name").asText());

        MvcResult unauth = mockMvc.perform(get("/api/auth/me")).andReturn();
        JsonNode unauthJson = objectMapper.readTree(unauth.getResponse().getContentAsString());
        assertTrue(unauthJson.path("code").asInt() == 401);

        String record = "{\"question\":\"job change this month\",\"cast\":[7,8,9,6,7,8],"
                + "\"holds\":[{\"dur\":1200,\"at\":1700000000000}],"
                + "\"ben\":\"乾为天\",\"bian\":\"天风姤\",\"clientTime\":\"2026-12-02 10:00\"}";
        JsonNode saved = json(post("/api/divination/records")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(record));
        assertEquals0(saved);

        JsonNode list = json(get("/api/divination/records?limit=5")
                .header("Authorization", "Bearer " + token));
        assertEquals0(list);
        assertTrue(list.path("data").size() == 1);
        assertTrue(list.path("data").get(0).path("question").asText().contains("job change"));

        JsonNode account = json(get("/api/laohuji/account")
                .header("Authorization", "Bearer " + token));
        assertEquals0(account);
        // 首次进入按当前配置赠送初始积分（默认 20）
        assertEquals(20, account.path("data").path("points").asInt());

        // 退出登录同时清除数据库与缓存
        JsonNode logout = json(post("/api/auth/logout").header("Authorization", "Bearer " + token));
        assertEquals0(logout);
        MvcResult afterLogout = mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token)).andReturn();
        assertTrue(objectMapper.readTree(afterLogout.getResponse().getContentAsString())
                .path("code").asInt() == 401);
        SysUser cleared = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, email));
        assertNull(cleared.getToken());
    }

    @Test
    void registrationRequiresName() throws Exception {
        String email = "noname@example.com";
        JsonNode codeResult = json(post("/api/auth/code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"));
        assertEquals0(codeResult);
        String devCode = codeResult.path("data").path("devCode").asText();

        JsonNode login = json(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"code\":\"" + devCode + "\"}"));
        assertEquals(400, login.path("code").asInt());
        assertNull(userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, email)));
    }

    @Test
    void tokenExpiryAndTamper() {
        Long uid = 123L;
        assertNull(tokenService.parse(null));
        assertNull(tokenService.parse("garbage"));
        String expired = tokenService.createWithExpiry(uid, System.currentTimeMillis() - 1000);
        assertNull(tokenService.parse(expired));
        String valid = tokenService.create(uid);
        assertNotNull(tokenService.parse(valid));
        assertNull(tokenService.parse(valid + "x"));
    }

    private JsonNode json(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder)
            throws Exception {
        MvcResult result = mockMvc.perform(builder).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private static void assertEquals0(JsonNode node) {
        assertTrue(node.path("code").asInt() == 0, node.toString());
    }
}
