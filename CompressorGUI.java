import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

public class CompressorGUI extends JFrame {
    private HuffmanCoder coder = new HuffmanCoder();
    private File selectedFile;
    private JLabel statusLabel;
    private JLabel fileLabel;

    public CompressorGUI() {
        setTitle("Huffman File Compressor");
        setSize(400, 250);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(5, 1, 10, 10));

        // UI Components
        JButton selectBtn = new JButton("Select File");
        JButton compressBtn = new JButton("Compress File");
        JButton decompressBtn = new JButton("Decompress File");
        fileLabel = new JLabel("No file selected", SwingConstants.CENTER);
        statusLabel = new JLabel("Ready", SwingConstants.CENTER);

        // Add components to Frame
        add(fileLabel);
        add(selectBtn);
        add(compressBtn);
        add(decompressBtn);
        add(statusLabel);

        // 1. Select File Action
        selectBtn.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            int option = fileChooser.showOpenDialog(this);
            if (option == JFileChooser.APPROVE_OPTION) {
                selectedFile = fileChooser.getSelectedFile();
                fileLabel.setText("Selected: " + selectedFile.getName());
                statusLabel.setText("Ready to process.");
            }
        });

        // 2. Compress Action
        compressBtn.addActionListener(e -> {
            if (selectedFile == null) {
                JOptionPane.showMessageDialog(this, "Please select a file first!");
                return;
            }
            try {
                File outFile = new File(selectedFile.getParent(), selectedFile.getName() + ".huff");
                statusLabel.setText("Compressing...");
                
                // Run in background thread to avoid freezing GUI
                new Thread(() -> {
                    try {
                        coder.compress(selectedFile, outFile);
                        SwingUtilities.invokeLater(() -> 
                            statusLabel.setText("Success! Saved as " + outFile.getName()));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        SwingUtilities.invokeLater(() -> 
                            statusLabel.setText("Error: " + ex.getMessage()));
                    }
                }).start();
            } catch (Exception ex) {
                statusLabel.setText("Error starting compression.");
            }
        });

        // 3. Decompress Action
        decompressBtn.addActionListener(e -> {
            if (selectedFile == null) {
                JOptionPane.showMessageDialog(this, "Please select a file first!");
                return;
            }
            try {
                // Remove .huff extension if present, otherwise add "decompressed_"
                String outName = selectedFile.getName().replace(".huff", "");
                if (outName.equals(selectedFile.getName())) {
                    outName = "decompressed_" + outName;
                }
                File outFile = new File(selectedFile.getParent(), outName);

                statusLabel.setText("Decompressing...");
                new Thread(() -> {
                    try {
                        coder.decompress(selectedFile, outFile);
                        SwingUtilities.invokeLater(() -> 
                            statusLabel.setText("Finished! Restored to " + outFile.getName()));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        SwingUtilities.invokeLater(() -> 
                            statusLabel.setText("Error: " + ex.getMessage()));
                    }
                }).start();
            } catch (Exception ex) {
                statusLabel.setText("Error starting decompression.");
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new CompressorGUI().setVisible(true);
        });
    }
}