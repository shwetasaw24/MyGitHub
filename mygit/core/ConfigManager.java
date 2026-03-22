package core;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class ConfigManager {

    public void setUser(String name, String email) throws Exception {
        FileWriter writer = new FileWriter(".mygit/config");
        writer.write("name=" + name + "\n");
        writer.write("email=" + email + "\n");
        writer.write("remote=C:\\SGT_HACKATHON\\mygit\\remote-repo\n");
        writer.close();
    }

    public Map<String, String> getUser() throws Exception {
        Map<String, String> map = new HashMap<>();

        Scanner sc = new Scanner(new File(".mygit/config"));
        while (sc.hasNextLine()) {
            String[] parts = sc.nextLine().split("=");
            map.put(parts[0], parts[1]);
        }
        sc.close();

        return map;
    }

    public String getRemote() throws Exception {
        
        List<String> lines = Files.readAllLines(Paths.get(".mygit/config"));
    
        for (String line : lines) {
            if (line.startsWith("remote=")) {
                return line.split("=",2)[1];
            }
        }
    
        throw new RuntimeException("Remote not configured");
    }

    
}