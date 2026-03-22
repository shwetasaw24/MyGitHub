package core;

import utils.HashUtil;

import java.io.*;
import java.nio.file.*;

public class ObjectStore {

    public String hashAndStore(String content) throws Exception {
        String hash = HashUtil.sha1(content);

        File file = new File(".mygit/objects/" + hash);
        if (!file.exists()) {
            Files.write(file.toPath(), content.getBytes());
        }

        return hash;
    }

    public String readFile(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)));
    }
}