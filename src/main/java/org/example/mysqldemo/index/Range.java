package org.example.mysqldemo.index;

import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;

public class Range <K extends Comparable<K>>{
    K left;
    boolean leftInclusive;
    K right;
    boolean rightInclusive;


    public Range<K> extractRange(Expression expr,String column){
        if(expr instanceof ConditionNode) {
            ConditionNode node = (ConditionNode)expr;

            if (!node.getColumn().equals(column)) {
                return null;
            }

            Range<K> range = new Range<>();
            K value = (K) node.getValue();

            switch (node.getOperator()) {
                case ">":
                    range.left = value;
                    range.leftInclusive = false;
                    break;
                case ">=":
                    range.left = value;
                    range.leftInclusive = true;
                    break;
                case "<=":
                    range.right = value;
                    range.rightInclusive = true;
                    break;
                case "<":
                    range.right = value;
                    range.rightInclusive = false;
                    break;
                case "=":
                    range.left = value;
                    range.right = value;
                    range.leftInclusive = true;
                    range.rightInclusive = true;
                    break;

            }
            return range;
        }

        if (expr instanceof AndNode) {
            Range<K> left = extractRange(((AndNode) expr).getLeft(), column);
            Range<K> right = extractRange(((AndNode) expr).getRight(), column);

            return intersect(left, right);
        }

        else if(expr instanceof OrNode){
            Range<K> left = extractRange(((OrNode) expr).getLeft(), column);
            Range<K> right = extractRange(((OrNode) expr).getRight(), column);

            return combine(left,right);
        }
        return null;
    }

    private Range<K> intersect(Range<K> r1, Range<K> r2) {
        if (r1 == null) return r2;
        if (r2 == null) return r1;

        Range<K> res = new Range<>();

        // 左边界取更大，并保留对应开闭区间
        if (r1.left == null) {
            res.left = r2.left;
            res.leftInclusive = r2.leftInclusive;
        } else if (r2.left == null) {
            res.left = r1.left;
            res.leftInclusive = r1.leftInclusive;
        } else {
            int cmp = r1.left.compareTo(r2.left);
            if (cmp > 0) {
                res.left = r1.left;
                res.leftInclusive = r1.leftInclusive;
            } else if (cmp < 0) {
                res.left = r2.left;
                res.leftInclusive = r2.leftInclusive;
            } else {
                res.left = r1.left;
                res.leftInclusive = r1.leftInclusive && r2.leftInclusive;
            }
        }

        // 右边界取更小，并保留对应开闭区间
        if (r1.right == null) {
            res.right = r2.right;
            res.rightInclusive = r2.rightInclusive;
        } else if (r2.right == null) {
            res.right = r1.right;
            res.rightInclusive = r1.rightInclusive;
        } else {
            int cmp = r1.right.compareTo(r2.right);
            if (cmp < 0) {
                res.right = r1.right;
                res.rightInclusive = r1.rightInclusive;
            } else if (cmp > 0) {
                res.right = r2.right;
                res.rightInclusive = r2.rightInclusive;
            } else {
                res.right = r1.right;
                res.rightInclusive = r1.rightInclusive && r2.rightInclusive;
            }
        }

        return res;
    }

    private Range<K> combine(Range<K> r1, Range<K> r2) {
        if (r1 == null) return r2;
        if (r2 == null) return r1;

        Range<K> res = new Range<>();

        // 左边界取更小
        if (r1.left == null || r2.left == null) {
            res.left = null;
            res.leftInclusive = false;
        } else {
            int cmp = r1.left.compareTo(r2.left);
            if (cmp < 0) {
                res.left = r1.left;
                res.leftInclusive = r1.leftInclusive;
            } else if (cmp > 0) {
                res.left = r2.left;
                res.leftInclusive = r2.leftInclusive;
            } else {
                res.left = r1.left;
                res.leftInclusive = r1.leftInclusive || r2.leftInclusive;
            }
        }

        // 右边界取更大
        if (r1.right == null || r2.right == null) {
            res.right = null;
            res.rightInclusive = false;
        } else {
            int cmp = r1.right.compareTo(r2.right);
            if (cmp > 0) {
                res.right = r1.right;
                res.rightInclusive = r1.rightInclusive;
            } else if (cmp < 0) {
                res.right = r2.right;
                res.rightInclusive = r2.rightInclusive;
            } else {
                res.right = r1.right;
                res.rightInclusive = r1.rightInclusive || r2.rightInclusive;
            }
        }

        return res;
    }

}
