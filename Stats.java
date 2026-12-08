package com.example.expensetracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Подсчёты по списку операций
public class Stats {

    public static class CategoryTotal {
        public String id;
        public String name;
        public int color;
        public double total;
    }

    // type: -1 все операции, иначе Operation.EXPENSE / Operation.INCOME
    public static List<Operation> filter(List<Operation> all, long from, long to, int type) {
        List<Operation> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Operation o = all.get(i);
            if (o.dateTime < from || o.dateTime >= to) {
                continue;
            }
            if (type != -1 && o.type != type) {
                continue;
            }
            result.add(o);
        }
        return result;
    }

    public static double sum(List<Operation> list, int type) {
        double sum = 0;
        for (int i = 0; i < list.size(); i++) {
            Operation o = list.get(i);
            if (o.type == type) {
                sum += o.amount;
            }
        }
        return sum;
    }

    public static List<CategoryTotal> byCategory(List<Operation> list, int type) {
        List<CategoryTotal> result = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            Operation o = list.get(i);
            if (o.type != type) {
                continue;
            }

            CategoryTotal found = null;
            for (int j = 0; j < result.size(); j++) {
                if (result.get(j).id.equals(o.categoryId)) {
                    found = result.get(j);
                }
            }

            if (found == null) {
                found = new CategoryTotal();
                found.id = o.categoryId;
                found.name = o.categoryName;
                found.color = o.categoryColor;
                result.add(found);
            }
            found.total += o.amount;
        }

        // самые большие траты сверху
        Collections.sort(result, (a, b) -> Double.compare(b.total, a.total));
        return result;
    }
}
