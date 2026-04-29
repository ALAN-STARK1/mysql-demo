package org.example.mysqldemo.index;

import lombok.Data;
import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;

import java.util.*;

@Data
public class BPlusTree<K extends Comparable<K>,V> {
    private int rank = 8;//阶数
    private Node<K,V> root;
    private LeafNode<K,V> head;



    public void insert(Node<K,V> node,K key, V value) {
        //查找叶子节点

        Node<K,V> child = node;
        //获取到定位的子节点
        while(!child.isLeaf()){

            InternalNode<K,V> internal = (InternalNode<K,V>) child;

            //定位节点插入位置
            int poi = Collections.binarySearch(node.getKeys(),key);

            //如果key存在
            if(poi >= 0){
                poi++;
                child = internal.getChildren().get(poi);
            }
            else{
                poi = - poi - 1;
                //定位到下一层
                child = internal.getChildren().get(poi);
            }
        }


        if(child.isLeaf()){
            LeafNode<K,V> leaf =  (LeafNode<K,V>) node;
            int poi = Collections.binarySearch(node.getKeys(),key);
            // 把RowID加入List
            if(poi >= 0){
                leaf.getValues().get(poi).add(value);
            }
            //key不存在则二分定位插入
            else{
                poi = - poi - 1;
                List<V> newList = new ArrayList<>();
                newList.add(value);
                leaf.getValues().add(poi,newList);
                if(head == null || (head.getKeys().get(0).compareTo(key) > 0 )){
                    head = leaf;
                }
            }
            //如果key的数量到达阶数M（设置为8）,开始分裂
            if(leaf.getValues().size() > rank){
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

        Node<K,V> child = node;
        //获取到定位的子节点
        while(!child.isLeaf()){

            InternalNode<K,V> internal = (InternalNode<K,V>) child;

            //定位节点插入位置
            int poi = Collections.binarySearch(node.getKeys(),key);

            //如果key存在
            if(poi >= 0){
                poi++;
                child = internal.getChildren().get(poi);
            }
            else{
                poi = - poi - 1;
                //定位到下一层
                child = internal.getChildren().get(poi);
            }
        }


        if(child.isLeaf()){
            LeafNode<K,V> leaf =  (LeafNode<K,V>) node;
            int poi = Collections.binarySearch(node.getKeys(),key);
            // 把RowID加入List
            if(poi >= 0){
                if(leaf.getValues().get(poi).contains(value)){

                }
                for(int i = 0;i < leaf.getValues().get(poi).size();i++){
                    V v = leaf.getValues().get(poi).get(i);
                    if(v.equals(value)){
                        leaf.getValues().get(poi).remove(i);
                    }
                    if(leaf.getValues().get(poi).isEmpty()){
                        leaf.getValues().remove(poi);
                    }
                }
            }
            //key不存在则二分定位插入
            else{
                poi = - poi - 1;
                List<V> newList = new ArrayList<>();
                newList.add(value);
                leaf.getValues().add(poi,newList);
                if(head == null || (head.getKeys().get(0).compareTo(key) > 0 )){
                    head = leaf;
                }
            }
            //如果key的数量到达阶数M（设置为8）,开始分裂
            if(leaf.getValues().size() > rank){
                split(leaf);
            }
        }

    }

    public void split(Node<K,V> node){
        InternalNode<K,V> parent = (InternalNode<K,V>) node.getParent();

        Node<K,V> rightNode;
        K upKey;

        if(node.isLeaf()){
            LeafNode<K,V> leftLeaf  = (LeafNode<K,V>) node;
            LeafNode<K,V> rightLeaf = new LeafNode<>();
            int mid = leftLeaf.getKeys().size() / 2;
            rightLeaf.getKeys().addAll(new ArrayList<>(leftLeaf.getKeys().size()));
            rightLeaf.getValues().addAll(new ArrayList<>(leftLeaf.getValues().subList(mid, leftLeaf.getValues().size())));

            // 清理左节点
            leftLeaf.getKeys().subList(mid, leftLeaf.getKeys().size()).clear();
            leftLeaf.getValues().subList(mid, leftLeaf.getValues().size()).clear();

            upKey = rightLeaf.getKeys().get(0);
            rightNode = rightLeaf;

            rightLeaf.setNext(leftLeaf.getNext());
            leftLeaf.setNext(rightLeaf);
        }
        else{
            InternalNode<K, V> leftInt = (InternalNode<K, V>) node;
            InternalNode<K, V> rightInt = new InternalNode<>();
            int mid = leftInt.getKeys().size() / 2;

            upKey = leftInt.getKeys().get(mid); // 内部节点：中间 Key 上移，不留在子节点

            // 迁移 Key 和 Children
            rightInt.getKeys().addAll(new ArrayList<>(leftInt.getKeys().subList(mid + 1, leftInt.getKeys().size())));
            rightInt.getChildren().addAll(new ArrayList<>(leftInt.getChildren().subList(mid + 1, leftInt.getChildren().size())));

            // 清理左节点
            leftInt.getKeys().subList(mid, leftInt.getKeys().size()).clear();
            leftInt.getChildren().subList(mid + 1, leftInt.getChildren().size()).clear();

            rightNode = rightInt;
        }

        int poi = Collections.binarySearch(parent.getKeys(), upKey);
        // 因为是新分裂出来的，poi 理论上应该是负数（即 -(插入点) - 1）
        int insertIndex = (poi >= 0) ? poi : -poi - 1;

        parent.getKeys().add(insertIndex, upKey);
        parent.getChildren().add(insertIndex + 1, rightNode); // 新子节点永远在 Key 的右侧
        rightNode.setParent(parent); // 记得维护新节点的父指针

        // 4. 递归检查父节点是否也满了
        if (parent.getKeys().size() >= rank) {
            split(parent);
        }

    }

    public Set<V> search(Expression expr,String column){
        if(expr instanceof ConditionNode){
            Set<V> result = new HashSet();
            return rangeSearch((ConditionNode)expr,column);
        }
        else if(expr instanceof AndNode){
            AndNode andNode = (AndNode)expr;
            Set<V> result1 = search(andNode.getLeft(),column);
            Set<V> result2 = search(andNode.getRight(),column);
            result1.retainAll(result2);
            return result1;
        }
        else if(expr instanceof OrNode){
            OrNode orNode = (OrNode)expr;
            Set<V> result1 = search(orNode.getLeft(),column);
            Set<V> result2 = search(orNode.getRight(),column);
            result1.addAll(result2);
        }
        return null;
    }



    /**
     * 范围查询主函数
     * @param conditionNode 查询条件（包含列、操作符、值）
     * @param column 当前索引对应的列名
     */
    public Set<V> rangeSearch(ConditionNode conditionNode, String column) {
        if (root == null || !conditionNode.getColumn().equals(column)) {
            return new HashSet<>();
        }

        String operator = conditionNode.getOperator();
        K targetKey = (K) conditionNode.getValue();
        Set<V> result = new HashSet<>();

        // 1. 定位起始叶子节点
        // 对于 < 或 <=，从最左侧叶子开始扫描即可
        // 对于 > 或 >= 或 =，需要先搜索目标 key 所在的叶子
        LeafNode<K, V> currLeaf;
        if (operator.contains("<")) {
            currLeaf = findFirstLeaf(root);
        } else {
            currLeaf = findLeafNode(root, targetKey);
        }

        // 2. 开始横向遍历叶子链表
        boolean keepScanning = true;
        while (currLeaf != null && keepScanning) {
            List<K> keys = currLeaf.getKeys();
            List<List<V>> values = currLeaf.getValues();

            for (int i = 0; i < keys.size(); i++) {
                K k = keys.get(i);
                int cmp = k.compareTo(targetKey);

                if (checkCondition(cmp, operator)) {
                    // 满足条件，加入结果集
                    result.addAll(values.get(i));
                } else if (shouldStopEarly(cmp, operator)) {
                    // 如果已经超过了查询范围（例如 > 查询时遇到了更小的值，或 < 查询遇到了更大的值）
                    keepScanning = false;
                    break;
                }
            }
            currLeaf = currLeaf.getNext();
        }

        return result;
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
