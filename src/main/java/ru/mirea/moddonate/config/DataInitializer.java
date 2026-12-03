package ru.mirea.moddonate.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.mirea.moddonate.model.Game;
import ru.mirea.moddonate.repository.GameRepository;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final GameRepository gameRepository;

    public DataInitializer(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    @Override
    public void run(String... args) {

        List<String> games = List.of(
                "Minecraft",
                "The Elder Scrolls V: Skyrim",
                "Fallout 4",
                "Terraria",
                "Stardew Valley",
                "Cyberpunk 2077",
                "Garry's Mod",
                "The Sims 4",
                "RimWorld",
                "Factorio"
        );

        for (String name : games) {
            if (gameRepository.findByName(name).isEmpty()) {
                gameRepository.save(new Game(name));
            }
        }
    }
}