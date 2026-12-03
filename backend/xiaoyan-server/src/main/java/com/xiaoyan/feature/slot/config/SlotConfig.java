package com.xiaoyan.feature.slot.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 老虎机全部可调参数。字段与 docs/prototypes/slot-machine-prototype.html 的 BOARD/SYMBOLS/
 * SPECIALS 结构一致；管理员通过 PUT /api/laohuji/config 保存后即时生效。
 * 用 public 字段便于 Jackson 直接映射，字段含义见设计文档 02。
 * 忽略未知字段，兼容老库配置 JSON 中已移除的参数（如 maxBetPerSpin）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SlotConfig {

    /** 配置版本号，每次保存自增 */
    public int version = 1;

    /** 24 格灯盘序列，每格 sym + size（size: small / big / lucky） */
    public List<Cell> board = new ArrayList<>();

    /** 每种符号大小格赔率：sym -> {small, big} */
    public Map<String, Odds> odds = new LinkedHashMap<>();

    /**
     * 幸运格结果池：6 种特殊奖 + id 为 eaten 的「被吃掉」，全部按 weight 互斥抽取。
     * 「被吃掉」mult=0、无点亮格；老配置的 luckyTriggerP 已在启动时换算成它的权重并移除。
     */
    public List<Special> specials = new ArrayList<>();

    /** 送灯配置：概率 + 次数权重 */
    public FreeSpin freeSpin = new FreeSpin();

    /** 比倍规则 */
    public DoubleRule doubleRule = new DoubleRule();

    /** 积分经济参数 */
    public Economy economy = new Economy();

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Cell {
        public String sym;
        public String size;
        /** 该格命中权重（默认 100，越大越容易被抽中；实际概率按 24 格权重归一） */
        public int hitWeight = 100;

        public Cell() {
        }

        public Cell(String sym, String size) {
            this.sym = sym;
            this.size = size;
            this.hitWeight = 100;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Odds {
        public int small;
        public int big;

        public Odds() {
        }

        public Odds(int small, int big) {
            this.small = small;
            this.big = big;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Special {
        public String id;
        public String name;
        public int weight;
        public int mult;
        public String cells;

        public Special() {
        }

        public Special(String id, String name, int weight, int mult, String cells) {
            this.id = id;
            this.name = name;
            this.weight = weight;
            this.mult = mult;
            this.cells = cells;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FreeSpin {
        /** 每次 spin 后送灯概率 */
        public double p = 0.12;
        /** 送灯次数权重：count 次 / weight 权重 */
        public List<FreeCount> times = new ArrayList<>();

        public FreeSpin() {
            times.add(new FreeCount(1, 70));
            times.add(new FreeCount(2, 22));
            times.add(new FreeCount(3, 8));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FreeCount {
        public int count;
        public int weight;

        public FreeCount() {
        }

        public FreeCount(int count, int weight) {
            this.count = count;
            this.weight = weight;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DoubleRule {
        /** 猜大小命中概率（0~1）；数字由服务端按此概率在区间内生成，判定与数字同源 */
        public double winP = 0.5;
        /** 最多连猜次数 */
        public int maxRounds = 5;
        /** 小：1 ~ smallMax */
        public int smallMax = 6;
        /** 大：bigMin ~ bigMax */
        public int bigMin = 7;
        public int bigMax = 12;

        public DoubleRule() {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Economy {
        /** 首次进入赠送积分 */
        public int initialPoints = 1000;
        /** 每日救济金 */
        public int reliefAmount = 500;

        public Economy() {
        }
    }
}
