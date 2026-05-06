package com.gs;

import java.io.*;
import java.util.Properties;

public class ConfigLoader {

    private Properties props = new Properties();

    public ConfigLoader() throws Exception {

        InputStream input = null;

        // 1️⃣ Try current working directory (works for JAR)
        File file = new File("config.properties");
        if (file.exists()) {
            input = new FileInputStream(file);
            System.out.println("Loaded config from working directory");
        }

        // 2️⃣ Try project root (IntelliJ)
        if (input == null) {
            file = new File("./config.properties");
            if (file.exists()) {
                input = new FileInputStream(file);
                System.out.println("Loaded config from project root");
            }
        }

        // 3️⃣ Try classpath (fallback)
        if (input == null) {
            input = getClass().getClassLoader()
                    .getResourceAsStream("config.properties");

            if (input != null) {
                System.out.println("Loaded config from classpath");
            }
        }

        if (input == null) {
            throw new FileNotFoundException("config.properties not found!");
        }

        props.load(input);
    }

    public String get(String key) {
        return props.getProperty(key);
    }

    public int getInt(String key) {
        return Integer.parseInt(props.getProperty(key));
    }
}