package com.aarocket.golemforgetmenot;

public class GolemForgetMeNotConfig {
    public static final int DEFAULT_VISITS_UNTIL_COOLDOWN = 24;
    public static final boolean DEFAULT_COMPLETE_STACKS = true;
    public static final boolean DEFAULT_PRIORITIZE_MATCHING_CHESTS = true;
    public static final int DEFAULT_HEIGHT_REACH = 3;

    private static int visitsUntilCooldown = DEFAULT_VISITS_UNTIL_COOLDOWN;
    private static boolean completeStacks = DEFAULT_COMPLETE_STACKS;
    private static boolean prioritizeMatchingChests = DEFAULT_PRIORITIZE_MATCHING_CHESTS;
    private static int heightReach = DEFAULT_HEIGHT_REACH;

    public static int getVisitsUntilCooldown() {
        return visitsUntilCooldown;
    }

    public static void setVisitsUntilCooldown(int value) {
        visitsUntilCooldown = value;
    }

    public static boolean getCompleteStacks() {
        return completeStacks;
    }

    public static void setCompleteStacks(boolean value) {
        completeStacks = value;
    }

    public static boolean getPrioritizeMatchingChests() {
        return prioritizeMatchingChests;
    }

    public static void setPrioritizeMatchingChests(boolean value) {
        prioritizeMatchingChests = value;
    }

    public static int getHeightReach() {
        return heightReach;
    }

    public static void setHeightReach(int value) {
        if (value < 2) value = 2;
        if (value > 4) {
            value = 4;
            GolemForgetMeNot.LOGGER.error("A copper golem reach height greater than 4 is likely to break! clamped to 4, create a github issue if you want more");
        }
        heightReach = value;
    }
}
