package com.xiaoyan.feature.slot.engine;

import com.xiaoyan.feature.slot.config.SlotConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 纯函数游戏引擎：输入配置 + 押注，输出完整结果。无 Spring / DB 依赖，便于单测。
 * 服务端权威：停格索引、大小赔率、幸运格特殊奖/被吃掉（按权重）、送灯、比倍数字全在这里生成。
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
        public String special;
        public int specialWin;
        public int freeSpins;
        public boolean canDouble;
        public int doubleBase;
        public int reward;
    }

    /**
     * 生成一次 spin 的完整结果。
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

        Round paid = round(config, bets, total);
        outcome.rounds.add(paid);
        outcome.special = paid.special;
        outcome.specialWin = paid.specialWin;
        outcome.reward += paid.roundWin;

        // 送灯：保留押注免费再跑。触发送灯时，付费轮与所有送灯轮的派彩一并留作比倍本金，
        // 落袋前都不加回积分，保证「两次收益都带入猜大小」且不会重复入账。
        int free = rollFreeCount(config);
        outcome.freeSpins = free;
        int doubleBase = paid.roundWin;
        for (int i = 0; i < free; i++) {
            Round r = round(config, bets, total);
            outcome.rounds.add(r);
            outcome.reward += r.roundWin;
            doubleBase += r.roundWin;
        }
        outcome.doubleBase = Math.max(0, doubleBase);
        outcome.canDouble = outcome.doubleBase > 0;
        return outcome;
    }

    /** 生成单轮结果 */
    private static Round round(SlotConfig config, Map<String, Integer> bets, int total) {
        Round r = new Round();
        int idx = pickCellIndex(config);
        SlotConfig.Cell cell = config.board.get(idx);
        r.stopIndex = idx;
        r.stopSymbol = cell.sym;
        r.size = cell.size;

        if ("lucky".equals(cell.size)) {
            // 幸运格：特殊奖与「被吃掉」同池按权重互斥抽取；幸运格不属于任何押注门，基础派彩为 0。
            // 抽到 eaten（或倍率为 0）即本轮无奖，special 保持 null，前端据此播放「被吃掉」演出。
            SlotConfig.Special sp = rollSpecial(config);
            if (sp != null && !"eaten".equals(sp.id) && sp.mult > 0) {
                r.luckyHit = true;
                r.special = sp.id;
                r.specialWin = Math.round((long) total * sp.mult);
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

    /**
     * 按每格命中权重抽停格索引；权重缺失（老配置）按默认 100 处理。
     * 全部为 0 时退化为等概率，保证引擎永远不会崩。
     */
    private static int pickCellIndex(SlotConfig config) {
        int n = config.board.size();
        long total = 0;
        for (SlotConfig.Cell cell : config.board) {
            if (cell != null && cell.hitWeight > 0) {
                total += cell.hitWeight;
            }
        }
        if (total <= 0) {
            return ThreadLocalRandom.current().nextInt(n);
        }
        long roll = (long) (ThreadLocalRandom.current().nextDouble() * total);
        long acc = 0;
        for (int i = 0; i < n; i++) {
            SlotConfig.Cell cell = config.board.get(i);
            if (cell != null && cell.hitWeight > 0) {
                acc += cell.hitWeight;
                if (roll < acc) {
                    return i;
                }
            }
        }
        return n - 1;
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

    /**
     * 比倍：服务端出 1~bigMax 的数字，供展示与判定同源。
     * 老配置没有 winP（默认 0.5）时保持原有均匀分布。
     */
    public static int doubleNumber(SlotConfig config) {
        return doubleNumber(config, null);
    }

    /**
     * 按猜中概率 winP 生成比倍数字。
     * winP 表示「玩家猜的方向被命中」的概率：先抛硬币决定本次是否命中，
     * 再在对应区间（小 1~smallMax / 大 bigMin~bigMax）内均匀取数，
     * 这样展示的数字与 doubleWin 的判定天然一致，且长期猜中率收敛到 winP。
     */
    public static int doubleNumber(SlotConfig config, String guess) {
        int smallMax = config.doubleRule.smallMax;
        int bigMin = config.doubleRule.bigMin;
        int bigMax = config.doubleRule.bigMax;
        double winP = config.doubleRule.winP;
        if (guess == null || (!"small".equals(guess) && !"big".equals(guess))) {
            return ThreadLocalRandom.current().nextInt(bigMax) + 1;
        }
        boolean wantSmall = "small".equals(guess);
        boolean hit = ThreadLocalRandom.current().nextDouble() < winP;
        if (wantSmall == hit) {
            return ThreadLocalRandom.current().nextInt(smallMax) + 1;
        }
        return ThreadLocalRandom.current().nextInt(bigMin, bigMax + 1);
    }

    /** 判断猜大小是否命中：number 与展示同源 */
    public static boolean doubleWin(SlotConfig config, int number, String guess) {
        boolean small = number <= config.doubleRule.smallMax;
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
