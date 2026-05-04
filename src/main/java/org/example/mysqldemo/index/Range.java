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
        Range<K> res = new Range<>();

        // 左边界取更大
        if (r1.left == null) res.left = r2.left;
        else if (r2.left == null) res.left = r1.left;
        else res.left = r1.left.compareTo(r2.left) > 0 ? r1.left : r2.left;

        // 右边界取更小
        if (r1.right == null) res.right = r2.right;
        else if (r2.right == null) res.right = r1.right;
        else res.right = r1.right.compareTo(r2.right) < 0 ? r1.right : r2.right;

        return res;
    }

    private Range<K> combine(Range<K> r1, Range<K> r2) {
        Range<K> res = new Range<>();

        // 左边界取更大
        if (r1.left == null) res.left = r2.left;
        else if (r2.left == null) res.left = r1.left;
        else res.left = r1.left.compareTo(r2.left) < 0 ? r1.left : r2.left;

        // 右边界取更小
        if (r1.right == null) res.right = r2.right;
        else if (r2.right == null) res.right = r1.right;
        else res.right = r1.right.compareTo(r2.right) > 0 ? r1.right : r2.right;

        return res;
    }

}
