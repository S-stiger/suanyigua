package com.xiaoyan.feature.slot.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;

/**
 * 老虎机参数的唯一入口。
 * - 首次启动把 DEFAULT_JSON 落库（幂等，已有记录不覆盖）；
 * - current() 先读缓存，未命中回查数据库并回填；
 * - save() 写库后立刻删除缓存，下一局 spin 读到新值 —— 管理员改动即时生效。
 */
@Service
@DependsOnDatabaseInitialization
public class SlotConfigService {

    private static final Logger log = LoggerFactory.getLogger(SlotConfigService.class);
    private static final String CONFIG_NAME = "default";
    private static final String CACHE_KEY = "slot:config:current";

    /** 默认参数：灯盘 24 格（大小交错 + 索引 9/21 幸运格）、大小赔率、6 特殊奖、送灯、比倍、经济。 */
    public static final String DEFAULT_JSON = "{"
            + "\"version\":1,"
            + "\"board\":["
            + "{\"sym\":\"apple\",\"size\":\"small\"},{\"sym\":\"orange\",\"size\":\"big\"},{\"sym\":\"grape\",\"size\":\"small\"},{\"sym\":\"bell\",\"size\":\"big\"},"
            + "{\"sym\":\"watermelon\",\"size\":\"small\"},{\"sym\":\"star\",\"size\":\"big\"},{\"sym\":\"seven\",\"size\":\"small\"},{\"sym\":\"apple\",\"size\":\"big\"},"
            + "{\"sym\":\"orange\",\"size\":\"small\"},{\"sym\":\"lucky\",\"size\":\"lucky\"},{\"sym\":\"grape\",\"size\":\"big\"},{\"sym\":\"bell\",\"size\":\"small\"},"
            + "{\"sym\":\"watermelon\",\"size\":\"big\"},{\"sym\":\"star\",\"size\":\"small\"},{\"sym\":\"seven\",\"size\":\"big\"},{\"sym\":\"bar\",\"size\":\"big\"},"
            + "{\"sym\":\"apple\",\"size\":\"small\"},{\"sym\":\"orange\",\"size\":\"big\"},{\"sym\":\"grape\",\"size\":\"small\"},{\"sym\":\"bell\",\"size\":\"big\"},"
            + "{\"sym\":\"watermelon\",\"size\":\"small\"},{\"sym\":\"lucky\",\"size\":\"lucky\"},{\"sym\":\"apple\",\"size\":\"small\"},{\"sym\":\"bar\",\"size\":\"big\"}"
            + "],"
            + "\"odds\":{"
            + "\"apple\":{\"small\":2,\"big\":5},\"orange\":{\"small\":3,\"big\":8},"
            + "\"grape\":{\"small\":5,\"big\":12},\"bell\":{\"small\":8,\"big\":18},"
            + "\"watermelon\":{\"small\":15,\"big\":30},\"star\":{\"small\":20,\"big\":45},"
            + "\"seven\":{\"small\":30,\"big\":60},\"bar\":{\"small\":100,\"big\":100}"
            + "},"
            + "\"luckyTriggerP\":0.55,"
            + "\"specials\":["
            + "{\"id\":\"grandSlam\",\"name\":\"大满贯\",\"weight\":2,\"mult\":200,\"cells\":\"all\"},"
            + "{\"id\":\"nineLights\",\"name\":\"九莲宝灯\",\"weight\":8,\"mult\":80,\"cells\":\"nine\"},"
            + "{\"id\":\"bigThree\",\"name\":\"大三元\",\"weight\":12,\"mult\":40,\"cells\":\"bigThree\"},"
            + "{\"id\":\"bigFour\",\"name\":\"大四喜\",\"weight\":10,\"mult\":30,\"cells\":\"bigFour\"},"
            + "{\"id\":\"smallThree\",\"name\":\"小三元\",\"weight\":25,\"mult\":15,\"cells\":\"smallThree\"},"
            + "{\"id\":\"train\",\"name\":\"开火车\",\"weight\":40,\"mult\":15,\"cells\":\"train\"}"
            + "],"
            + "\"freeSpin\":{\"p\":0.12,\"times\":[{\"count\":1,\"weight\":70},{\"count\":2,\"weight\":22},{\"count\":3,\"weight\":8}]},"
            + "\"doubleRule\":{\"maxRounds\":5,\"smallMax\":6,\"bigMin\":7,\"bigMax\":12},"
            + "\"economy\":{\"initialPoints\":20,\"reliefAmount\":500,\"maxBetPerSpin\":500}"
            + "}";

    private final SlotConfigMapper mapper;
    private final CacheStore cache;
    private final ObjectMapper json = new ObjectMapper();
    private final long cacheTtlMillis;

    public SlotConfigService(SlotConfigMapper mapper, CacheStore cache,
                             @Value("${slot.config-cache-ttl-seconds:300}") long cacheTtlSeconds) {
        this.mapper = mapper;
        this.cache = cache;
        this.cacheTtlMillis = TimeUnit.SECONDS.toMillis(cacheTtlSeconds);
    }

    /** 首次启动落库默认配置；已有配置不覆盖。 */
    @PostConstruct
    public void init() {
        SlotConfigEntity existing = mapper.selectOne(
                new LambdaQueryWrapper<SlotConfigEntity>().eq(SlotConfigEntity::getName, CONFIG_NAME));
        if (existing == null) {
            SlotConfigEntity entity = new SlotConfigEntity();
            entity.setName(CONFIG_NAME);
            entity.setConfigJson(DEFAULT_JSON);
            entity.setVersion(1);
            mapper.insert(entity);
            log.info("老虎机参数已初始化：写入默认配置 v1");
            return;
        }
        migrateLegacyInitialPoints(existing);
    }

    /**
     * 老库兼容：旧默认配置的初始积分是 1000，且从未被管理员改过（version=1），
     * 启动时一次性改为新默认值 20；已调整过的配置保持原样。
     */
    private void migrateLegacyInitialPoints(SlotConfigEntity entity) {
        try {
            SlotConfig cfg = json.readValue(entity.getConfigJson(), SlotConfig.class);
            if (cfg.version == 1 && cfg.economy != null && cfg.economy.initialPoints == 1000) {
                cfg.economy.initialPoints = 20;
                entity.setConfigJson(json.writeValueAsString(cfg));
                mapper.updateById(entity);
                cache.remove(CACHE_KEY);
                log.info("老配置迁移：初始积分 1000 → 20");
            }
        } catch (Exception e) {
            log.warn("老配置迁移检查失败，保留原有配置", e);
        }
    }

    /** 读取当前配置：缓存优先，未命中回查数据库。 */
    public SlotConfig current() {
        String cached = cache.get(CACHE_KEY);
        if (cached != null) {
            try {
                return json.readValue(cached, SlotConfig.class);
            } catch (Exception e) {
                log.warn("缓存配置解析失败，回查数据库", e);
            }
        }
        SlotConfigEntity entity = loadEntity();
        try {
            SlotConfig cfg = json.readValue(entity.getConfigJson(), SlotConfig.class);
            cache.put(CACHE_KEY, entity.getConfigJson(), cacheTtlMillis);
            return cfg;
        } catch (Exception e) {
            throw new IllegalStateException("数据库配置解析失败", e);
        }
    }

    /** 读取当前配置原始 JSON（供管理页展示）。 */
    public String currentJson() {
        SlotConfigEntity entity = loadEntity();
        return entity.getConfigJson();
    }

    /**
     * 保存新配置并立即生效：写库 → 删除缓存 → 之后每次 spin 都重新从库加载。
     */
    public SlotConfig save(SlotConfig config, Long adminId) {
        validate(config);
        SlotConfigEntity entity = loadEntity();
        int nextVersion = (entity.getVersion() == null ? 1 : entity.getVersion()) + 1;
        config.version = nextVersion;
        String serialized;
        try {
            serialized = json.writeValueAsString(config);
        } catch (Exception e) {
            throw new BusinessException(400, "配置序列化失败");
        }
        entity.setConfigJson(serialized);
        entity.setVersion(nextVersion);
        entity.setUpdatedBy(adminId);
        mapper.updateById(entity);
        cache.remove(CACHE_KEY);
        log.info("老虎机参数已更新：v{}（管理员 {}）", nextVersion, adminId);
        return config;
    }

    private SlotConfigEntity loadEntity() {
        SlotConfigEntity entity = mapper.selectOne(
                new LambdaQueryWrapper<SlotConfigEntity>().eq(SlotConfigEntity::getName, CONFIG_NAME));
        if (entity == null) {
            init();
            entity = mapper.selectOne(
                    new LambdaQueryWrapper<SlotConfigEntity>().eq(SlotConfigEntity::getName, CONFIG_NAME));
        }
        return entity;
    }

    /** 基本校验：灯盘 24 格、赔率齐全、特殊奖权重 > 0、概率在 [0,1]。 */
    private void validate(SlotConfig c) {
        if (c.board == null || c.board.size() != 24) {
            throw new BusinessException(400, "灯盘必须为 24 格");
        }
        int lucky = 0;
        for (SlotConfig.Cell cell : c.board) {
            if (cell == null || cell.sym == null || cell.size == null) {
                throw new BusinessException(400, "灯盘格位字段不完整");
            }
            if ("lucky".equals(cell.size)) {
                lucky++;
            } else if (!"small".equals(cell.size) && !"big".equals(cell.size)) {
                throw new BusinessException(400, "灯盘格位 size 只能是 small/big/lucky");
            } else if (c.odds == null || !c.odds.containsKey(cell.sym)) {
                throw new BusinessException(400, "灯盘符号 " + cell.sym + " 缺少赔率配置");
            }
        }
        if (lucky < 1) {
            throw new BusinessException(400, "至少需要一个幸运格");
        }
        if (c.luckyTriggerP < 0 || c.luckyTriggerP > 1) {
            throw new BusinessException(400, "幸运格触发概率必须在 0~1");
        }
        if (c.freeSpin == null || c.freeSpin.p < 0 || c.freeSpin.p > 1
                || c.freeSpin.times == null || c.freeSpin.times.isEmpty()) {
            throw new BusinessException(400, "送灯配置不合法");
        }
        if (c.specials == null || c.specials.isEmpty()) {
            throw new BusinessException(400, "至少配置一个特殊奖");
        }
        int totalWeight = 0;
        for (SlotConfig.Special s : c.specials) {
            if (s == null || s.id == null || s.mult <= 0 || s.weight <= 0) {
                throw new BusinessException(400, "特殊奖配置不合法");
            }
            totalWeight += s.weight;
        }
        if (totalWeight <= 0) {
            throw new BusinessException(400, "特殊奖权重合计必须大于 0");
        }
        if (c.doubleRule == null || c.doubleRule.smallMax >= c.doubleRule.bigMin
                || c.doubleRule.maxRounds < 1) {
            throw new BusinessException(400, "比倍规则不合法");
        }
        if (c.economy == null || c.economy.initialPoints < 0 || c.economy.reliefAmount < 0
                || c.economy.maxBetPerSpin < 1) {
            throw new BusinessException(400, "经济参数不合法");
        }
    }
}
