package ru.leti.schedulebot;

import java.util.List;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

/**
 * Telegram-бот: принимает сообщения, разбирает команды и отправляет ответы.
 */
public class ScheduleBot extends TelegramLongPollingBot {

    private static final String BOT_NAME = "leti1_schedule_bot";

    private static final String[] DAYS = {
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};

    private static final String HELP_TEXT = "Бот расписания ЛЭТИ\n\n"
            + "Команды:\n"
            + "near_lesson ГРУППА - ближайшее занятие\n"
            + "tomorrow ГРУППА - расписание на завтра\n"
            + "monday 1 ГРУППА - расписание на день (monday ... saturday)\n"
            + "all 1 ГРУППА - расписание на всю неделю\n\n"
            + "Неделя: 1 (нечётная) или 2 (чётная).\n"
            + "Пример: monday 1 5354";

    private final String token;
    private final ScheduleService service = new ScheduleService();

    public ScheduleBot(String token) {
        this.token = token;
    }

    @Override
    public String getBotUsername() {
        return BOT_NAME;
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        long chatId = update.getMessage().getChatId();
        String text = update.getMessage().getText().trim();

        List<String> answers;
        try {
            answers = handle(text);
        } catch (RuntimeException e) {
            e.printStackTrace();
            answers = List.of("Внутренняя ошибка бота.");
        } catch (Exception e) {
            // Ожидаемые ошибки (неверная команда, группа не найдена, API недоступен)
            answers = List.of(e.getMessage());
        }

        for (String answer : answers) {
            send(chatId, answer);
        }
    }

    // Разбирает команду и возвращает список сообщений для отправки.
    private List<String> handle(String text) throws Exception {
        String[] parts = text.split("\\s+");

        String command = parts[0].toLowerCase();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        int at = command.indexOf('@'); // "/help@my_bot" -> "help"
        if (at >= 0) {
            command = command.substring(0, at);
        }

        if (command.equals("start") || command.equals("help")) {
            return List.of(HELP_TEXT);
        }
        if (command.equals("near_lesson")) {
            checkParamCount(parts, 1);
            return List.of(service.nearLesson(parseGroup(parts[1])));
        }
        if (command.equals("tomorrow")) {
            checkParamCount(parts, 1);
            return List.of(service.tomorrow(parseGroup(parts[1])));
        }
        if (command.equals("all")) {
            checkParamCount(parts, 2);
            return service.week(parseGroup(parts[2]), parseWeek(parts[1]));
        }

        int day = dayIndex(command);
        if (day >= 0) {
            checkParamCount(parts, 2);
            return List.of(service.day(parseGroup(parts[2]), day, parseWeek(parts[1])));
        }

        throw new Exception("Неизвестная команда. Список команд: /help");
    }

    private void checkParamCount(String[] parts, int expected) throws Exception {
        if (parts.length - 1 != expected) {
            throw new Exception("Неверное число параметров. Справка: /help");
        }
    }

    private String parseGroup(String group) throws Exception {
        if (!group.matches("[0-9A-Za-z]{3,10}")) {
            throw new Exception("Некорректный номер группы. Пример: 5354");
        }
        return group;
    }

    private int parseWeek(String week) throws Exception {
        week = week.toLowerCase();
        if (week.equals("1") || week.equals("odd")) {
            return 1;
        }
        if (week.equals("2") || week.equals("even")) {
            return 2;
        }
        throw new Exception("Неделя должна быть 1 (нечётная) или 2 (чётная).");
    }

    // Номер дня недели по названию (0 = monday) или -1, если такого дня нет.
    private int dayIndex(String name) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private void send(long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}
