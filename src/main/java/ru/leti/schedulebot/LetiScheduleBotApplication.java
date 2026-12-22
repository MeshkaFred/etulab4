package ru.leti.schedulebot;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

public class LetiScheduleBotApplication {

    public static void main(String[] args) throws TelegramApiException {
        String token = System.getenv("TOKEN");
        if (token == null || token.isBlank()) {
            System.out.println("Не задана переменная окружения TOKEN");
            return;
        }

        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
        api.registerBot(new ScheduleBot(token));
        System.out.println("Бот запущен");
    }
}
