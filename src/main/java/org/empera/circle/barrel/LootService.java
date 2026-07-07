package org.empera.circle.barrel;

import org.bukkit.inventory.ItemStack;
import org.empera.circle.config.LootTier;
import org.empera.circle.config.WeightedItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LootService {

    private final Random random = new Random();

    public List<ItemStack> rollLoot(List<LootTier> tiers, long elapsedSeconds, int itemCount) {
        LootTier tier = selectTier(tiers, elapsedSeconds);
        List<ItemStack> result = new ArrayList<>();
        if (tier == null || tier.items().isEmpty()) {
            return result;
        }

        int totalWeight = tier.items().stream().mapToInt(WeightedItem::weight).sum();
        if (totalWeight <= 0) {
            return result;
        }

        for (int i = 0; i < itemCount; i++) {
            WeightedItem picked = pick(tier.items(), totalWeight);
            if (picked == null) {
                continue;
            }
            int amount = picked.minAmount() >= picked.maxAmount()
                    ? picked.minAmount()
                    : picked.minAmount() + random.nextInt(picked.maxAmount() - picked.minAmount() + 1);
            result.add(new ItemStack(picked.material(), Math.max(1, amount)));
        }
        return result;
    }

    private LootTier selectTier(List<LootTier> tiers, long elapsedSeconds) {
        LootTier best = null;
        for (LootTier tier : tiers) {
            if (tier.minSecondsElapsed() <= elapsedSeconds
                    && (best == null || tier.minSecondsElapsed() > best.minSecondsElapsed())) {
                best = tier;
            }
        }
        return best;
    }

    private WeightedItem pick(List<WeightedItem> items, int totalWeight) {
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (WeightedItem item : items) {
            cumulative += item.weight();
            if (roll < cumulative) {
                return item;
            }
        }
        return null;
    }
}
