package ru.leti.schedulebot;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Загружает расписание группы из API ЛЭТИ и превращает JSON в список занятий.
 */
public class EtuClient {

    private static final String URL = "https://digital.etu.ru/api/mobile/schedule?groupNumber=";

    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    // Классы ниже повторяют структуру JSON:
    // { "5354": { "days": { "0": { "lessons": [ { "name": ..., ... } ] }, "1": ... } } }
    // Gson сам заполняет поля по совпадению имён; лишние поля JSON он игнорирует.
    private static class GroupData {
        Map<String, DayData> days;
    }

    private static class DayData {
        List<LessonData> lessons;
    }

    private static class LessonData {
        String name;
        String subjectType;
        String week;
        String teacher;
        @SerializedName("start_time")
        String startTime;
        @SerializedName("end_time")
        String endTime;
        String room;
        String form;
    }

    public List<Lesson> loadLessons(String group) throws Exception {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(URL + group))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new Exception("Сервер расписания вернул ошибку " + response.statusCode()
                        + ". Попробуйте позже.");
            }

            Type type = new TypeToken<Map<String, GroupData>>() { }.getType();
            Map<String, GroupData> root = gson.fromJson(response.body(), type);
            GroupData data = root == null ? null : root.get(group);
            if (data == null || data.days == null || data.days.isEmpty()) {
                throw new Exception("Расписание для группы " + group + " не найдено.");
            }

            List<Lesson> lessons = new ArrayList<>();
            for (int day = 0; day < 7; day++) {
                DayData dayData = data.days.get(String.valueOf(day));
                if (dayData == null || dayData.lessons == null) {
                    continue;
                }
                for (LessonData item : dayData.lessons) {
                    lessons.add(new Lesson(
                            day,
                            toWeekNumber(item.week),
                            orEmpty(item.name),
                            orEmpty(item.subjectType),
                            orEmpty(item.teacher),
                            orEmpty(item.startTime),
                            orEmpty(item.endTime),
                            orEmpty(item.room),
                            orEmpty(item.form)));
                }
            }
            return lessons;
        } catch (IOException | InterruptedException | JsonSyntaxException e) {
            throw new Exception("Не удалось получить расписание. Попробуйте позже.");
        }
    }

    // Если поля нет в JSON, Gson оставляет null - заменяем на пустую строку.
    private String orEmpty(String text) {
        return text == null ? "" : text;
    }

    private int toWeekNumber(String week) {
        if ("1".equals(week)) {
            return 1;
        }
        if ("2".equals(week)) {
            return 2;
        }
        return 0; // занятие каждую неделю
    }
}
