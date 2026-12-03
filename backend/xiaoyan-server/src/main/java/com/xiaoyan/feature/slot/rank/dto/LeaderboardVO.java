package com.xiaoyan.feature.slot.rank.dto;

import java.util.ArrayList;
import java.util.List;

/** 积分排行榜：所有登录用户可读，前 20 名 + 当前用户自己的名次。 */
public class LeaderboardVO {

    private final List<Item> list = new ArrayList<>();
    private Item me;

    public static class Item {
        private final int rank;
        private final String name;
        private final int points;

        public Item(int rank, String name, int points) {
            this.rank = rank;
            this.name = name;
            this.points = points;
        }

        public int getRank() {
            return rank;
        }

        public String getName() {
            return name;
        }

        public int getPoints() {
            return points;
        }
    }

    public List<Item> getList() {
        return list;
    }

    public Item getMe() {
        return me;
    }

    public void setMe(Item me) {
        this.me = me;
    }
}
