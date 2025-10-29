package me.jardine.watson;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) throws IOException {
        World world = new World();
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(args[0]))) {
            String lines = reader.lines().collect(Collectors.joining("\n"));
            world.read(lines);
        }
        System.out.println(world);
    }
}
