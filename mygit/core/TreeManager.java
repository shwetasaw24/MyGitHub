package core;

import utils.HashUtil;

import java.nio.file.*;
import java.util.*;

public class TreeManager {

    public String buildTree() throws Exception {

        List<String> lines = Files.readAllLines(Paths.get(".mygit/index"));

        StringBuilder treeData = new StringBuilder();

        for (String line : lines) {
            String[] parts = line.split(" ");
            String file = parts[0];
            String hash = parts[1];

            if (hash.equals("DELETED")) continue;

            treeData.append("blob ")
                    .append(hash)
                    .append(" ")
                    .append(file)
                    .append("\n");
        }

        String treeString = treeData.toString();
        String treeHash = HashUtil.sha1(treeString);

        Files.write(Paths.get(".mygit/objects/" + treeHash), treeString.getBytes());

        return treeHash;
    }
}