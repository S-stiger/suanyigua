package com.xiaoyan.feature.slot.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 老虎机全部可调参数。字段与 docs/prototypes/slot-machine-prototype.html 的 BOARD/SYMBOLS/
 * SPECIALS 结构一致；管理员通过 PUT /api/laohuji/config 保存后即时生效。
 * 用 public 字段便于 Jackson 直接映射，字段含义见设计文档 02。
 */
public class SlotConfig {

    /** 配置版本号，每次保存自增 */
    public int version = 1;

    /** 24 格灯盘序列，每格 sym + size（size: small / big / lucky） */
    public List<Cell> board = new ArrayList<>();

    /** 每种符号大小格赔率：sym -> {small, big} */
    public Map<String, Odds> odds = new LinkedHashMap<>();

    /** 命中幸运格后触发特殊奖的概率，其余被吃掉 */
    public double luckyTriggerP = 0.55;

    /** 6 种特殊奖：id / 名称 / 触发权重 / 派彩倍率 / 点亮格表现 */
    public List<Special> specials = new ArrayList<>();

    /** 送灯配置：概率 + 次数权重 */
    public FreeSpin freeSpin = new FreeSpin();

    /** 比倍规则 */
    public DoubleRule doubleRule = new DoubleRule();

    /** 积分经济参数 */
    public Economy economy = new Economy();

    public static class Cell {
        public String sym;
        public String size;

        public Cell() {
        }

        public Cell(String sym, String size) {
            this.sym = sym;
            this.size = size;
        }
    }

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

    public static class DoubleRule {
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

    public static class Economy {
        /** 首次进入赠送积分 */
        public int initialPoints = 1000;
        /** 每日救济金 */
        public int reliefAmount = 500;
        /** 单次总押注上限 */
        public int maxBetPerSpin = 500;

        public Economy() {
        }
    }
}
