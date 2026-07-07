package org.empera.circle.config;

import java.util.List;

public record LootTier(int minSecondsElapsed, List<WeightedItem> items) {
}
