package core;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

public class RepositoryManager {

    public void init() throws Exception {
        File repo = new File(".mygit");
    
        if (repo.exists()) {
            System.out.println("Repository already exists");
            return;
        }
    
        // create root
        repo.mkdir();
    
        // create directories
        new File(".mygit/objects").mkdirs();
        new File(".mygit/refs/heads").mkdirs();   // 🔥 important
    
        // create files
        new File(".mygit/index").createNewFile();
        new File(".mygit/config").createNewFile();
    
        // set HEAD → main branch
        Files.write(Paths.get(".mygit/HEAD"), "ref: refs/heads/main".getBytes());
    
        // create main branch file
        Files.write(Paths.get(".mygit/refs/heads/main"), "".getBytes());
    
        System.out.println("Repository initialized");
    }
    public boolean isRepoInitialized() {
        return new File(".mygit").exists();
    }

    
}