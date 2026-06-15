package com.claw.cli;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Slf4j
@Component
public class CliInputAdapter implements InputAdapter {

    private final Scanner scanner = new Scanner(System.in);

    @Override
    public String readInput() {
        System.out.print("\n[你] ");
        return scanner.nextLine().trim();
    }

    @Override
    public void output(String message) {
        System.out.println("\n[Claw] " + message);
    }

    @Override
    public String type() {
        return "cli";
    }
}
