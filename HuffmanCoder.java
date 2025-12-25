import java.io.*;
import java.nio.file.Files;
import java.util.*;

public class HuffmanCoder {

    // Flag to indicate if file is compressed (1) or just stored (0)
    private static final byte COMPRESSED_MODE = 1;
    private static final byte RAW_MODE = 0;

    // --- COMPRESSION ---
    public void compress(File inputFile, File outputFile) throws IOException {
        byte[] originalContent = Files.readAllBytes(inputFile.toPath());
        
        // 1. Try to compress in memory first
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        boolean compressionSuccessful = attemptCompression(originalContent, buffer);

        // 2. Decide: Save Compressed or Original?
        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(outputFile))) {
            
            // If compression saved space (and overhead didn't make it bigger)
            if (compressionSuccessful && buffer.size() < originalContent.length) {
                dos.writeByte(COMPRESSED_MODE); // Write Flag: 1
                buffer.writeTo(dos);            // Write Compressed Data
            } else {
                // Compression made it worse or failed -> Store Original
                dos.writeByte(RAW_MODE);        // Write Flag: 0
                dos.write(originalContent);     // Write Original Data
            }
        }
    }

    // Helper: Compresses data into a stream, returns false if it detects it's getting too big
    private boolean attemptCompression(byte[] input, OutputStream out) throws IOException {
        // A. Calculate frequencies
        Map<Byte, Integer> freqMap = new HashMap<>();
        for (byte b : input) {
            freqMap.put(b, freqMap.getOrDefault(b, 0) + 1);
        }

        // Edge case: Empty file
        if (freqMap.isEmpty()) return false;

        // B. Build Tree and Codes
        HuffmanNode root = buildTree(freqMap);
        Map<Byte, String> huffmanCodes = new HashMap<>();
        generateCodes(root, "", huffmanCodes);

        // C. Write to the buffer (simulating file write)
        try (DataOutputStream dos = new DataOutputStream(out)) {
            // Write Frequency Map
            dos.writeInt(freqMap.size());
            for (Map.Entry<Byte, Integer> entry : freqMap.entrySet()) {
                dos.writeByte(entry.getKey());
                dos.writeInt(entry.getValue());
            }

            // Write Data Bits
            BitOutputStream bos = new BitOutputStream(dos);
            for (byte b : input) {
                String code = huffmanCodes.get(b);
                for (char c : code.toCharArray()) {
                    bos.writeBit(c == '1' ? 1 : 0);
                }
            }
            bos.close(); // Flushes remaining bits
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // --- DECOMPRESSION ---
    public void decompress(File inputFile, File outputFile) throws IOException {
        try (DataInputStream dis = new DataInputStream(new FileInputStream(inputFile))) {
            
            // 1. Read the Mode Flag
            byte mode = dis.readByte();

            if (mode == RAW_MODE) {
                // Just copy the rest of the file directly
                byte[] restOfFile = dis.readAllBytes();
                Files.write(outputFile.toPath(), restOfFile);
            } else {
                // Proceed with Huffman Decompression
                decompressHuffmanStream(dis, outputFile);
            }
        }
    }

    private void decompressHuffmanStream(DataInputStream dis, File outputFile) throws IOException {
        // 1. Read Frequency Map
        Map<Byte, Integer> freqMap = new HashMap<>();
        int mapSize = dis.readInt();
        for (int i = 0; i < mapSize; i++) {
            byte b = dis.readByte();
            int freq = dis.readInt();
            freqMap.put(b, freq);
        }

        // 2. Rebuild Tree
        HuffmanNode root = buildTree(freqMap);
        int totalCharacters = root.frequency; 

        // 3. Read Data and Decode
        BitInputStream bis = new BitInputStream(dis);
        HuffmanNode current = root;
        List<Byte> decodedBytes = new ArrayList<>();
        
        for (int i = 0; i < totalCharacters; i++) {
            while (current.left != null || current.right != null) {
                int bit = bis.readBit();
                if (bit == -1) throw new IOException("Unexpected End of File");
                
                if (bit == 0) current = current.left;
                else current = current.right;
            }
            decodedBytes.add(current.data);
            current = root; 
        }

        // 4. Write Output
        byte[] result = new byte[decodedBytes.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = decodedBytes.get(i);
        }
        Files.write(outputFile.toPath(), result);
    }

    // --- HELPER METHODS (Standard Huffman Logic) ---
    private HuffmanNode buildTree(Map<Byte, Integer> freqMap) {
        PriorityQueue<HuffmanNode> pq = new PriorityQueue<>();
        for (Map.Entry<Byte, Integer> entry : freqMap.entrySet()) {
            pq.add(new HuffmanNode(entry.getKey(), entry.getValue()));
        }
        while (pq.size() > 1) {
            HuffmanNode left = pq.poll();
            HuffmanNode right = pq.poll();
            HuffmanNode parent = new HuffmanNode(null, left.frequency + right.frequency);
            parent.left = left;
            parent.right = right;
            pq.add(parent);
        }
        return pq.poll();
    }

    private void generateCodes(HuffmanNode node, String code, Map<Byte, String> huffmanCodes) {
        if (node == null) return;
        if (node.left == null && node.right == null) {
            huffmanCodes.put(node.data, code);
        }
        generateCodes(node.left, code + "0", huffmanCodes);
        generateCodes(node.right, code + "1", huffmanCodes);
    }

    // --- INNER CLASSES FOR BIT MANIPULATION ---
    private static class BitOutputStream {
        private DataOutputStream out;
        private int currentByte = 0;
        private int numBitsFilled = 0;

        public BitOutputStream(DataOutputStream out) { this.out = out; }

        public void writeBit(int bit) throws IOException {
            currentByte = (currentByte << 1) | bit;
            numBitsFilled++;
            if (numBitsFilled == 8) {
                out.writeByte(currentByte);
                numBitsFilled = 0;
                currentByte = 0;
            }
        }
        public void close() throws IOException {
            while (numBitsFilled != 0) writeBit(0);
        }
    }

    private static class BitInputStream {
        private DataInputStream in;
        private int currentByte;
        private int numBitsRemaining = 0;

        public BitInputStream(DataInputStream in) { this.in = in; }

        public int readBit() throws IOException {
            if (numBitsRemaining == 0) {
                currentByte = in.read();
                if (currentByte == -1) return -1;
                numBitsRemaining = 8;
            }
            numBitsRemaining--;
            return (currentByte >> numBitsRemaining) & 1;
        }
    }
}