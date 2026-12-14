package com.example.pbthub.util;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * .mbs 多方块结构文件读取器。
 *
 * 文件格式（大端）：
 *   byte[4]  magic      = "MBS1"
 *   int      stringCount
 *   repeat stringCount 次： int byteLength + byte[byteLength]（UTF-8）
 *   int      rowCount
 *   repeat rowCount 次： int columnCount + int[columnCount]（字符串表下标）
 *
 * 返回的 String[][] 与 GTNH structurelib 的 shape 语义一致，
 * 直接交给 StructureUtility.transpose() 后 addShape() 即可。
 */
public final class MbsStructureCodec {

    private static final byte[] MAGIC = { 'M', 'B', 'S', '1' };

    private MbsStructureCodec() {}

    public static String[][] read(InputStream inputStream) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(inputStream))) {
            for (byte expected : MAGIC) {
                if (in.readByte() != expected) {
                    throw new IOException("不是合法的 .mbs 结构文件");
                }
            }

            int stringCount = in.readInt();
            if (stringCount < 0) throw new IOException("字符串表大小非法");
            String[] table = new String[stringCount];
            for (int i = 0; i < stringCount; i++) {
                int len = in.readInt();
                if (len < 0) throw new IOException("字符串长度非法");
                byte[] bytes = new byte[len];
                in.readFully(bytes);
                table[i] = new String(bytes, StandardCharsets.UTF_8);
            }

            int rowCount = in.readInt();
            if (rowCount < 0) throw new IOException("行数非法");
            String[][] structure = new String[rowCount][];
            for (int row = 0; row < rowCount; row++) {
                int columnCount = in.readInt();
                if (columnCount < 0) throw new IOException("列数非法");
                structure[row] = new String[columnCount];
                for (int col = 0; col < columnCount; col++) {
                    int index = in.readInt();
                    if (index < 0 || index >= table.length) {
                        throw new IOException("字符串表下标越界: " + index);
                    }
                    structure[row][col] = table[index];
                }
            }
            return structure;
        }
    }

    /** 从 classpath 读取，例如 readResource("/assets/mymod/multiblock/foo.mbs") */
    public static String[][] readResource(String path) {
        ClassLoader cl = MbsStructureCodec.class.getClassLoader();
        try (InputStream in = cl.getResourceAsStream(path.startsWith("/") ? path.substring(1) : path)) {
            if (in == null) throw new IllegalStateException("找不到结构文件: " + path);
            return read(in);
        } catch (IOException e) {
            throw new IllegalStateException("读取结构文件失败: " + path, e);
        }
    }

    /** 调试用：把结构按行打印出来 */
    public static void dump(String[][] structure) {
        List<String> lines = new ArrayList<>();
        for (String[] row : structure) {
            StringBuilder sb = new StringBuilder();
            for (String cell : row) sb.append('|').append(cell);
            sb.append('|');
            lines.add(sb.toString());
        }
        for (String line : lines) {
            System.out.println(line);
        }
    }
}
