package com.yourjavaguy.beanbrawl.match.engine;

import java.util.ArrayList;
import java.util.List;

/** A line-based diff (longest common subsequence), enough for files of a few hundred lines. */
public record LineDiff(String unified, int added, int removed) {

    private static final int MAX_LINES = 2_000;

    public boolean isEmpty() {
        return added == 0 && removed == 0;
    }

    public static LineDiff between(String before, String after) {
        List<String> left = normalizedLines(before);
        List<String> right = normalizedLines(after);
        if (left.size() > MAX_LINES || right.size() > MAX_LINES) {
            return new LineDiff("", right.size(), left.size());
        }
        int[][] common = new int[left.size() + 1][right.size() + 1];
        for (int i = left.size() - 1; i >= 0; i--) {
            for (int j = right.size() - 1; j >= 0; j--) {
                common[i][j] = left.get(i).equals(right.get(j))
                        ? common[i + 1][j + 1] + 1
                        : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }
        var lines = new ArrayList<String>();
        int added = 0;
        int removed = 0;
        int i = 0;
        int j = 0;
        while (i < left.size() || j < right.size()) {
            if (i < left.size() && j < right.size() && left.get(i).equals(right.get(j))) {
                lines.add("  " + left.get(i));
                i++;
                j++;
            } else if (j < right.size() && (i == left.size() || common[i][j + 1] >= common[i + 1][j])) {
                lines.add("+ " + right.get(j));
                added++;
                j++;
            } else {
                lines.add("- " + left.get(i));
                removed++;
                i++;
            }
        }
        return new LineDiff(String.join("\n", lines), added, removed);
    }

    private static List<String> normalizedLines(String text) {
        return text.strip().lines().map(String::stripTrailing).toList();
    }
}
