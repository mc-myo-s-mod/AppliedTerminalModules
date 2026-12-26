package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One request can fill at most nine slots. A slot can hold just one exact variant of an ingredient. */
final class RecipeFillPlan<K> {
    record Input<K>(int slot, int present, Map<K, Integer> limits) {}
    record Addition<K>(int slot, K key, int amount) {}

    private final List<Input<K>> inputs;
    private final Map<K, Integer> stock;
    private final Map<K, Integer> local;
    private final int powerLimit;

    RecipeFillPlan(List<Input<K>> inputs, Map<K, Integer> stock) {
        this(inputs, stock, Map.of(), Integer.MAX_VALUE);
    }

    RecipeFillPlan(List<Input<K>> inputs, Map<K, Integer> stock, Map<K, Integer> local, int powerLimit) {
        this.local = local;
        this.powerLimit = powerLimit;
        this.inputs = inputs;
        this.stock = stock;
    }

    List<Addition<K>> maximum() {
        int low = 0;
        int high = inputs.stream().mapToInt(input -> input.limits.values().stream()
                .mapToInt(Integer::intValue).max().orElse(0)).min().orElse(0);
        List<Addition<K>> best = List.of();
        while (low < high) {
            int target = low + (high - low + 1) / 2;
            var plan = tryFill(target);
            if (plan == null) {
                high = target - 1;
            } else {
                low = target;
                best = plan;
            }
        }
        return best;
    }

    private List<Addition<K>> tryFill(int target) {
        List<Addition<K>> result = new ArrayList<>();
        var reserved = new HashMap<K, Integer>();
        // Occupied inputs only accept their current key. Reserve them before matching empty slots.
        for (var input : inputs) {
            if (input.present == 0 || input.present >= target) continue;
            var key = input.limits.keySet().iterator().next();
            int needed = target - input.present;
            if (reserved.merge(key, needed, Integer::sum) > stock.getOrDefault(key, 0)) return null;
            result.add(new Addition<>(input.slot, key, needed));
        }

        // Every empty input needs exactly target units. Reassign earlier flexible choices
        // when a later ingredient can only take one of those variants (e.g. oak vs any wood).
        Map<K, List<Input<K>>> assigned = new LinkedHashMap<>();
        for (var input : inputs) {
            if (input.present == 0 && !assign(input, target, reserved, assigned)) return null;
        }
        int powered = 0;
        for (var entry : reserved.entrySet()) {
            powered += Math.max(0, entry.getValue() - local.getOrDefault(entry.getKey(), 0));
        }
        if (powered > powerLimit) return null;
        assigned.forEach((key, choices) -> choices.forEach(input -> result.add(new Addition<>(input.slot, key, target))));
        result.sort(java.util.Comparator.comparingInt(Addition::slot));
        return result;
    }

    // Reassigning a full slot changes no totals along the path. Only the last key
    // needs more items, so choose the reachable key that costs the least extra ME power.
    private boolean assign(Input<K> input, int target, Map<K, Integer> reserved,
            Map<K, List<Input<K>>> assigned) {
        var queue = new ArrayDeque<Input<K>>();
        var reachedBy = new HashMap<K, Input<K>>();
        var previous = new HashMap<Integer, K>();
        queue.add(input);
        K best = null;
        int bestCost = Integer.MAX_VALUE;
        while (!queue.isEmpty() && bestCost > 0) {
            var next = queue.remove();
            for (var option : next.limits.entrySet()) {
                K key = option.getKey();
                if (option.getValue() < target || reachedBy.putIfAbsent(key, next) != null) continue;
                int used = reserved.getOrDefault(key, 0);
                if (stock.getOrDefault(key, 0) - used >= target) {
                    int cost = target - Math.max(0, local.getOrDefault(key, 0) - used);
                    if (cost < bestCost) {
                        best = key;
                        bestCost = Math.max(0, cost);
                        if (bestCost == 0) break;
                    }
                }
                for (var other : assigned.getOrDefault(key, List.of())) {
                    previous.put(other.slot, key);
                    queue.add(other);
                }
            }
        }
        if (best == null) return false;
        reserved.merge(best, target, Integer::sum);
        while (best != null) {
            var choice = reachedBy.get(best);
            assigned.computeIfAbsent(best, ignored -> new ArrayList<>()).add(choice);
            best = previous.get(choice.slot);
            if (best != null) assigned.get(best).remove(choice);
        }
        return true;
    }
}
