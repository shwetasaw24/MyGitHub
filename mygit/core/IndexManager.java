package core;

import java.io.FileWriter;

public class IndexManager {

    public void add(String filePath, String hash) throws Exception {
        FileWriter writer = new FileWriter(".mygit/index", true);
        writer.write(filePath + " " + hash + "\n");
        writer.close();
    }
}