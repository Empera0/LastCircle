package org.empera.circle.config;

import org.bukkit.Material;

public record WeightedItem(Material material, int minAmount, int maxAmount, int weight) {
}
