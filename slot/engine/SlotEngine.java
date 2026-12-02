package com.suanyigua.slot.engine;

import com.suanyigua.slot.config.SlotConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 纯函数游戏引擎：输入配置 + 押注，输出完整结果。无 Spring / DB 依赖，便于单测。
 * 服务端权威：停格索引、大小赔率、幸运格触发/吃掉、特殊奖、送灯、比倍数字全在这里生成。
 */
public final class SlotEngine {

    private SlotEngine() {
    }

    /** 一轮结果 */
    public static class Round {
        public int stopIndex;
        public String stopSymbol;
        public String size;
        public Integer odds;
        public int bet;
        public int baseWin;
        /** 幸运格是否触发了特殊奖（false 且 size=lucky 表示被吃掉） */
        public boolean luckyHit;
        public String special;
        public int specialWin;
        public int roundWin;

        public Round() {
        }
    }

    /** 整次 spin 的结果 */
    public static class SpinOutcome {
        public List<Round> rounds = new ArrayList<>();
        /** 付费轮产生的特殊奖（供展示） */
        public String special;
        public int specialWin;
        /** 送灯次数 */
        public int freeSpins;
        /** 付费轮是否有派彩（可进入比倍） */
        public boolean canDouble;
        /** 比倍本金 = 付费轮 roundWin */
        public int doubleBase;
        /** 本次加分合计（含所有轮次与特殊奖） */
        public int reward;
    }

    /**
     * 生成一次 spin 的完整结果。
     *
     * @param config 当前生效配置（每次调用都从 SlotConfigService 读最新）
     * @param bets   押注 Map（sym -> 分值），仅 8 种符号有效
     */
    public static SpinOutcome spin(SlotConfig config, Map<String, Integer> bets) {
        SpinOutcome outcome = new SpinOutcome();
        int total = 0;
        for (Integer v : bets.values()) {
            if (v != null && v > 0) {
                total += v;
            }
        }

        Round paid = round(config, bets, total, false);
        outcome.rounds.add(paid);
        outcome.special = paid.special;
        outcome.specialWin = paid.specialWin;
        outcome.canDouble = paid.roundWin > 0;
        outcome.doubleBase = paid.roundWin;
        outcome.reward += paid.roundWin;

        // 送灯：保留押注，免费再跑；送灯轮派彩直接入账，不参与比倍
        int free = rollFreeCount(config);
        outcome.freeSpins = free;
        for (int i = 0; i < free; i++) {
            Round r = round(config, bets, total, true);
            outcome.rounds.add(r);
            outcome.reward += r.roundWin;
        }
        return outcome;
    }

    /** 生成单轮结果 */
    private static Round round(SlotConfig config, Map<String, Integer> bets, int total, boolean free) {
        Round r = new Round();
        int idx = ThreadLocalRandom.current().nextInt(config.board.size());
        SlotConfig.Cell cell = config.board.get(idx);
        r.stopIndex = idx;
        r.stopSymbol = cell.sym;
        r.size = cell.size;

        if ("lucky".equals(cell.size)) {
            // 幸运格：可能触发特殊奖，也可能被吃掉；幸运格不属于任何押注门，基础派彩为 0
            if (ThreadLocalRandom.current().nextDouble() < config.luckyTriggerP) {
                SlotConfig.Special sp = rollSpecial(config);
                if (sp != null) {
                    r.luckyHit = true;
                    r.special = sp.id;
                    r.specialWin = Math.round((long) total * sp.mult);
                }
            }
            r.roundWin = r.specialWin;
            return r;
        }

        SlotConfig.Odds odds = config.odds.get(cell.sym);
        int odd = ("big".equals(cell.size)) ? odds.big : odds.small;
        r.odds = odd;
        r.bet = bets.getOrDefault(cell.sym, 0);
        r.baseWin = r.bet * odd;
        r.roundWin = r.baseWin;
        return r;
    }

    /** 按权重互斥抽一个特殊奖 */
    private static SlotConfig.Special rollSpecial(SlotConfig config) {
        int total = 0;
        for (SlotConfig.Special s : config.specials) {
            total += s.weight;
        }
        if (total <= 0) {
            return null;
        }
        int roll = ThreadLocalRandom.current().nextInt(total);
        int acc = 0;
        for (SlotConfig.Special s : config.specials) {
            acc += s.weight;
            if (roll < acc) {
                return s;
            }
        }
        return config.specials.get(config.specials.size() - 1);
    }

    /** 送灯次数：先判概率，再按次数权重抽 1~3 次 */
    private static int rollFreeCount(SlotConfig config) {
        if (ThreadLocalRandom.current().nextDouble() >= config.freeSpin.p) {
            return 0;
        }
        int total = 0;
        for (SlotConfig.FreeCount f : config.freeSpin.times) {
            total += f.weight;
        }
        if (total <= 0) {
            return 1;
        }
        int roll = ThreadLocalRandom.current().nextInt(total);
        int acc = 0;
        for (SlotConfig.FreeCount f : config.freeSpin.times) {
            acc += f.weight;
            if (roll < acc) {
                return f.count;
            }
        }
        return config.freeSpin.times.get(0).count;
    }

    /** 比倍：服务端出 1~12，判断大小；返回是否猜中 */
    public static boolean doubleWin(SlotConfig config, String guess) {
        int n = ThreadLocalRandom.current().nextInt(config.doubleRule.bigMax) + 1;
        boolean small = n <= config.doubleRule.smallMax;
        return "small".equals(guess) ? small : !small;
    }

    /** 特殊奖点亮格：供前端演出使用，返回灯盘索引列表 */
    public static List<Integer> specialCells(SlotConfig config, String specialId) {
        if (specialId == null) {
            return Collections.emptyList();
        }
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < config.board.size(); i++) {
            all.add(i);
        }
        if ("grandSlam".equals(specialId)) {
            return all;
        }
        if ("nineLights".equals(specialId)) {
            int start = ThreadLocalRandom.current().nextInt(config.board.size());
            List<Integer> cells = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                cells.add((start + i) % config.board.size());
            }
            return cells;
        }
        // 三元 / 四喜 / 开火车：从灯盘中挑对应符号的格位
        String[] wanted;
        if ("bigThree".equals(specialId)) {
            wanted = new String[]{"watermelon", "star", "seven"};
        } else if ("smallThree".equals(specialId)) {
            wanted = new String[]{"orange", "grape", "bell"};
        } else if ("bigFour".equals(specialId)) {
            wanted = new String[]{"seven", "seven", "seven", "seven"};
        } else if ("train".equals(specialId)) {
            wanted = new String[]{"bell", "bell", "bell"};
        } else {
            return Collections.emptyList();
        }
        List<Integer> cells = new ArrayList<>();
        for (String sym : wanted) {
            for (int i = 0; i < config.board.size(); i++) {
                if (sym.equals(config.board.get(i).sym)) {
                    cells.add(i);
                    break;
                }
            }
        }
        return cells;
    }
}
