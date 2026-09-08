package org.example.mysqldemo.index;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Component
@Data
public class BPlusTree<K extends Comparable<K>,V> {
    private int rank = 8;//阶数

    private Node<K,V> root;
    @Autowired
    private LeafNode<K,V> head;

    public BPlusTree() {
        root = new LeafNode<>();
    }

    public void insert(Node<K,V> node, K key, V value) {


            //查找叶子节点
            Node<K, V> child = node;

            //获取到定位的子节点
            while (!child.isLeaf()) {

                InternalNode<K, V> internal = (InternalNode<K, V>) child;

                //定位节点插入位置
                int poi = Collections.binarySearch(internal.getKeys(), key);

                //如果key存在
                if (poi >= 0) {
                    poi++;
                    child = internal.getChildren().get(poi);
                } else {
                    poi = -poi - 1;
                    //定位到下一层
                    child = internal.getChildren().get(poi);
                }

            }


            if (child.isLeaf()) {
                LeafNode<K, V> leaf = (LeafNode<K, V>) child;
                int poi = Collections.binarySearch(leaf.getKeys(), key);
                // 把RowID加入List
                if (poi >= 0) {
                    leaf.getValues().get(poi).add(value);
                }
                //key不存在则二分定位插入
                else {
                    poi = -poi - 1;
                    leaf.getKeys().add(poi, key);
                    List<V> newList = new ArrayList<>();
                    newList.add(value);
                    leaf.getValues().add(poi, newList);
                    if (head == null || (head.getKeys().get(0).compareTo(key) > 0)) {
                        head = leaf;
                    }
                }
                //如果key的数量到达阶数M（设置为8）,开始分裂
                if (leaf.getKeys().size() > rank) {
                    split(leaf);
                }
            }
    }

    /**
     * 根据键值删除节点索引数据
     * @param node 根节点
     * @param key 列名对应值
     * @param value 索引id
     */
    public void deleteValue(Node<K,V> node,K key, V value){
        //查找叶子节点
            Node<K, V> child = node;
            //获取到定位的子节点
            while (!child.isLeaf()) {

                InternalNode<K, V> internal = (InternalNode<K, V>) child;

                //定位节点插入位置
                int poi = Collections.binarySearch(internal.getKeys(), key);
                int childIdx = poi >= 0 ? poi + 1 : -poi - 1;
                child = internal.getChildren().get(childIdx);
            }


            if (child.isLeaf()) {
                LeafNode<K, V> leaf = (LeafNode<K, V>) child;
                int poi = Collections.binarySearch(leaf.getKeys(), key);
                // 把RowID加入List
                if (poi >= 0) {
                    if (leaf.getValues().get(poi).contains(value)) {

                    }
                    for (int i = 0; i < leaf.getValues().get(poi).size(); i++) {
                        // 移除对应的一条 rowId
                        List<V> rowIdList = leaf.getValues().get(poi);
                        rowIdList.remove(value);

                        // 如果该key下没有任何rowId了：同步删掉 key 和 value 位置
                        if (rowIdList.isEmpty()) {
                            leaf.getKeys().remove(poi);
                            leaf.getValues().remove(poi);
                        }
                    }
                }
                //key不存在则二分定位插入
//            else{
//                poi = - poi - 1;
//                List<V> newList = new ArrayList<>();
//                newList.add(value);
//                leaf.getValues().add(poi,newList);
//                if(head == null || (head.getKeys().get(0).compareTo(key) > 0 )){
//                    head = leaf;
//                }
//            }
                //如果key的数量到达阶数M（设置为8）,开始分裂
                if (leaf.getKeys().size() > rank) {
                    split(leaf);
                }
            }

    }

    public void split(Node<K,V> node){
        //  先获取父节点
        Node<K, V> parent = node.getParent();

        if (parent == null) {
            InternalNode<K, V> newRoot = new InternalNode<>();
            node.setParent(newRoot);       // 旧节点认新根做父亲
            newRoot.getChildren().add(node); // 新根把旧节点当孩子
            this.root = newRoot;           // 整棵树的根换成新根
            parent = newRoot;               // 把parent指向新根！
        }


        InternalNode<K, V> parentNode = (InternalNode<K, V>) parent;
        Node<K, V> rightNode;
        K upKey;

        if (node.isLeaf()) {
            LeafNode<K, V> leftLeaf = (LeafNode<K, V>) node;
            LeafNode<K, V> rightLeaf = new LeafNode<>();

            int mid = leftLeaf.getKeys().size() / 2;

            // 复制右半部分
            rightLeaf.getKeys().addAll(leftLeaf.getKeys().subList(mid, leftLeaf.getKeys().size()));
            rightLeaf.getValues().addAll(leftLeaf.getValues().subList(mid, leftLeaf.getValues().size()));

            // 清理左边
            leftLeaf.getKeys().subList(mid, leftLeaf.getKeys().size()).clear();
            leftLeaf.getValues().subList(mid, leftLeaf.getValues().size()).clear();

            // 维护叶子链表
            rightLeaf.setNext(leftLeaf.getNext());
            leftLeaf.setNext(rightLeaf);

            // 设置父节点
            rightLeaf.setParent(parentNode);
            upKey = rightLeaf.getKeys().get(0);
            rightNode = rightLeaf;

        } else {
            InternalNode<K, V> leftInt = (InternalNode<K, V>) node;
            InternalNode<K, V> rightInt = new InternalNode<>();

            int mid = leftInt.getKeys().size() / 2;
            upKey = leftInt.getKeys().get(mid);

            // 迁移 keys & children
            rightInt.getKeys().addAll(leftInt.getKeys().subList(mid + 1, leftInt.getKeys().size()));
            rightInt.getChildren().addAll(leftInt.getChildren().subList(mid + 1, leftInt.getChildren().size()));

            // 清理左边
            leftInt.getKeys().subList(mid, leftInt.getKeys().size()).clear();
            leftInt.getChildren().subList(mid + 1, leftInt.getChildren().size()).clear();

            // 孩子认新父亲
            for (Node<K, V> child : rightInt.getChildren()) {
                child.setParent(rightInt);
            }

            rightInt.setParent(parentNode);
            rightNode = rightInt;
        }

        // 4. 把提升的key插入父节点
        int poi = Collections.binarySearch(parentNode.getKeys(), upKey);
        int insertIndex = poi >= 0 ? poi : -poi - 1;

        parentNode.getKeys().add(insertIndex, upKey);
        parentNode.getChildren().add(insertIndex + 1, rightNode);

        // 5. 父节点满了 → 递归分裂
        if (parentNode.getKeys().size() >= rank) {
            split(parentNode);
        }
    }

    public Set<V> search(Expression expr,String column){
//        todo在遍历树时，仅锁定当前正在操作的节点及其父节点，而不是锁定整棵树。当子节点确认不会触发分裂时，立即释放父节点的锁。

            // OR 可能是不相交区间，不能压成一个 Range，仍按并集处理
            if (expr instanceof OrNode) {
                OrNode orNode = (OrNode) expr;
                Set<V> result1 = search(orNode.getLeft(), column);
                Set<V> result2 = search(orNode.getRight(), column);
                if (result1 == null) {
                    return result2;
                }
                if (result2 == null) {
                    return result1;
                }
                result1.addAll(result2);
                return result1;
            }

            Range<K> range = new Range<K>().extractRange(expr, column);
            if (range == null) {
                return new HashSet<>();
            }
            return rangeSearch(range);
    }



//    /**
//     * 范围查询主函数
//     * @param conditionNode 查询条件（包含列、操作符、值）
//     * @param column 当前索引对应的列名
//     */
//    public Set<V> rangeSearch(ConditionNode conditionNode, String column) {
//            if (root == null || !conditionNode.getColumn().equals(column)) {
//                return new HashSet<>();
//            }
//
//            String operator = conditionNode.getOperator();
//            K targetKey = (K) conditionNode.getValue();
//            Set<V> result = new HashSet<>();
//
//            // 1. 定位起始叶子节点
//            // 对于 < 或 <=，从最左侧叶子开始扫描即可
//            // 对于 > 或 >= 或 =，需要先搜索目标 key 所在的叶子
//            LeafNode<K, V> currLeaf;
//            if (operator.contains("<")) {
//                currLeaf = findFirstLeaf(root);
//            } else {
//                currLeaf = findLeafNode(root, targetKey);
//            }
//
//            // 2. 开始横向遍历叶子链表
//            boolean keepScanning = true;
//            while (currLeaf != null && keepScanning) {
//                List<K> keys = currLeaf.getKeys();
//                List<List<V>> values = currLeaf.getValues();
//
//                for (int i = 0; i < keys.size(); i++) {
//                    K k = keys.get(i);
//                    int cmp = k.compareTo(targetKey);
//
//                    if (checkCondition(cmp, operator)) {
//                        // 满足条件，加入结果集
//                        result.addAll(values.get(i));
//                    } else if (shouldStopEarly(cmp, operator)) {
//                        // 如果已经超过了查询范围（例如 > 查询时遇到了更小的值，或 < 查询遇到了更大的值）
//                        keepScanning = false;
//                        break;
//                    }
//                }
//                currLeaf = currLeaf.getNext();
//            }
//
//            return result;
//    }

    public Set<V> rangeSearch(Range<K> range){
        Set<V> result = new HashSet<>();
        if (root == null || range == null) {
            return result;
        }
        if (range.left != null && range.right != null) {
            int boundCmp = range.left.compareTo(range.right);
            if (boundCmp > 0 || (boundCmp == 0 && (!range.leftInclusive || !range.rightInclusive))) {
                return result;
            }
        }

        LeafNode<K, V> currLeaf = range.left != null
                ? findLeafNode(root, range.left)
                : findFirstLeaf(root);

        while (currLeaf != null) {
            List<K> keys = currLeaf.getKeys();
            List<List<V>> values = currLeaf.getValues();
            for (int i = 0; i < keys.size(); i++) {
                K k = keys.get(i);
                if (pastRightBound(k, range)) {
                    return result;
                }
                if (inRange(k, range)) {
                    result.addAll(values.get(i));
                }
            }
            currLeaf = currLeaf.getNext();
        }
        return result;
    }

    private boolean inRange(K key, Range<K> range) {
        if (range.left != null) {
            int cmp = key.compareTo(range.left);
            if (range.leftInclusive ? cmp < 0 : cmp <= 0) {
                return false;
            }
        }
        if (range.right != null) {
            int cmp = key.compareTo(range.right);
            if (range.rightInclusive ? cmp > 0 : cmp >= 0) {
                return false;
            }
        }
        return true;
    }

    private boolean pastRightBound(K key, Range<K> range) {
        if (range.right == null) {
            return false;
        }
        int cmp = key.compareTo(range.right);
        return range.rightInclusive ? cmp > 0 : cmp >= 0;
    }


    /**
     * index.json 里叶子 next 被 @JsonIgnore 丢掉了，启动后必须按树序重建，
     * 否则范围查询只能扫到第一个叶子，跨叶条件会空结果或行为异常。
     */
    public void rebuildLeafLinks() {
        if (root == null) {
            head = null;
            return;
        }
        List<LeafNode<K, V>> leaves = new ArrayList<>();
        collectLeaves(root, leaves);
        for (int i = 0; i < leaves.size(); i++) {
            leaves.get(i).setNext(i + 1 < leaves.size() ? leaves.get(i + 1) : null);
        }
        head = leaves.isEmpty() ? null : leaves.get(0);
    }

    private void collectLeaves(Node<K, V> node, List<LeafNode<K, V>> leaves) {
        if (node == null) {
            return;
        }
        if (node.isLeaf()) {
            leaves.add((LeafNode<K, V>) node);
            return;
        }
        InternalNode<K, V> internal = (InternalNode<K, V>) node;
        if (internal.getChildren() == null) {
            return;
        }
        for (Node<K, V> child : internal.getChildren()) {
            collectLeaves(child, leaves);
        }
    }

    // 辅助方法：递归查找包含 key 的叶子节点
    private LeafNode<K, V> findLeafNode(Node<K, V> node, K key) {
        if (node.isLeaf()) {
            return (LeafNode<K, V>) node;
        }
        InternalNode<K, V> internal = (InternalNode<K, V>) node;
        int poi = Collections.binarySearch(internal.getKeys(), key);
        // binarySearch 没找到时返回 -(insertion point) - 1
        int childIdx = poi >= 0 ? poi + 1 : -poi - 1;
        return findLeafNode(internal.getChildren().get(childIdx), key);
    }

    // 辅助方法：查找整棵树最左侧的叶子
    private LeafNode<K, V> findFirstLeaf(Node<K, V> node) {
        if (node.isLeaf()) return (LeafNode<K, V>) node;
        return findFirstLeaf(((InternalNode<K, V>) node).getChildren().get(0));
    }

    // 辅助方法：判断当前 Key 是否满足运算符要求
    private boolean checkCondition(int cmp, String op) {
        switch (op) {
            case "=":  return cmp == 0;
            case ">":  return cmp > 0;
            case ">=": return cmp >= 0;
            case "<":  return cmp < 0;
            case "<=": return cmp <= 0;
            default:   return false;
        }
    }

    // 辅助方法：判断是否可以提前停止扫描以优化性能
    private boolean shouldStopEarly(int cmp, String op) {
        // 如果是 < 或 <= 查询，一旦当前 key 已经大于目标，后面就不必看了
        if ((op.equals("<") || op.equals("<=")) && cmp > 0) return true;
        // 对于 > 或 >= 查询，通常需要扫描到最后，除非索引是有序的（B+树索引天然有序）
        return false;
    }

    //    public V search(Node<K,V> node,K key){
//        //在当前节点搜索第一个比target大的key的位置i,然后进入第i个子节点
//        int poi = Collections.binarySearch(node.getKeys(),key);
//        if(node.isLeaf()){
//            LeafNode<K,V> leaf =  (LeafNode<K,V>) node;
//            if(poi >= 0){
//                return (V) leaf.getValues().get(poi);
//            } else{
//                return null;
//            }
//        }
//        else if(!node.isLeaf()){
//            InternalNode<K,V> internal = (InternalNode<K,V>) node;
//            if(poi >= 0){
//                poi = poi + 1;
//                return search(internal.getChildren().get(poi),key);
//            }
//            else if(poi < 0){
//                poi =  -poi - 1;
//                return search(internal.getChildren().get(poi),key);
//            }
//
//
//        }
//        return null;
//    }


//    //范围查询
//    public List<V> rangeSearch(Node<K,V> node, ConditionNode conditionNode,String column){
//        List<V> list = new ArrayList<>();
//        String col = conditionNode.getColumn();
//        String operator = conditionNode.getOperator();
//        K key = (K) conditionNode.getValue();
//        if(!conditionNode.getColumn().equals(column)){
//            return  null;
//        }
//        if(node.isLeaf()){
//            LeafNode<K,V> leaf  = (LeafNode<K,V>) node;
//            int poi = Collections.binarySearch(leaf.getKeys(),key);
//            if(operator.equalsIgnoreCase("=")){
//                if(poi >= 0){
//                    return leaf.getValues().get(poi);
//                }
//                else{
//                    return null;
//                }
//            }
//            else if(operator.equalsIgnoreCase(">")){
//                poi = poi >=0 ? poi : -poi - 1;
//                //这里未找到索引位置是不是大了一位
//                for(int i = poi; i < leaf.getKeys().size(); i++){
//                    list.addAll(leaf.getValues().get(i));
//                }
//
//                while(leaf.getNext() != null){
//                    leaf = leaf.getNext();
//                    for(int i = poi; i < leaf.getKeys().size(); i++){
//                        list.addAll(leaf.getValues().get(i));
//                    }
//                }
//            }
//            else if(operator.equalsIgnoreCase("<")){
//                poi = poi >=0 ? poi : -poi - 1;
//                //从头节点开始往后查询
//                while(head.getKeys().get(head.getKeys().size()-1).compareTo(key) > 0){
//                    for(int i = poi; i < head.getKeys().size(); i++){
//                        list.addAll(head.getValues().get(i));
//                    }
//                }
//                for(int i = 0; i < poi; i++){
//                    list.addAll(leaf.getValues().get(i));
//                }
//            }
//        }
//        else if(!node.isLeaf()){
//            InternalNode<K,V> internalNode = (InternalNode<K,V>) node;
//            int poi = Collections.binarySearch(internalNode.getKeys(),(K)conditionNode.getValue());
//            int nextPoi = poi >= 0 ? poi : -poi - 1;
//
//            node = internalNode.getChildren().get(nextPoi);
//            return rangeSearch(node,conditionNode,column);
//
//        }
//        return list;
//    }

}
