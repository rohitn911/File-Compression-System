import java.io.Serializable;

public class HuffmanNode implements Comparable<HuffmanNode>, Serializable {
    int frequency;
    Byte data; // Null for internal nodes, Byte value for leaf nodes
    HuffmanNode left;
    HuffmanNode right;

    public HuffmanNode(Byte data, int frequency) {
        this.data = data;
        this.frequency = frequency;
    }

    // Used for sorting nodes in the PriorityQueue (lowest frequency has highest priority)
    @Override
    public int compareTo(HuffmanNode other) {
        return this.frequency - other.frequency;
    }
}
