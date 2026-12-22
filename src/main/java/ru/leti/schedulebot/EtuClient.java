package ru.leti.schedulebot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Загружает расписание группы из API ЛЭТИ и превращает JSON в список занятий.
 */
public class EtuClient {

    private static final String URL = "https://digital.etu.ru/api/mobile/schedule?groupNumber=";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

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

            // Структура JSON: { "5354": { "days": { "0": { "lessons": [ ... ] }, "1": ... } } }
            JsonNode days = mapper.readTree(response.body()).path(group).path("days");
            if (days.size() == 0) {
                throw new Exception("Расписание для группы " + group + " не найдено.");
            }

            List<Lesson> lessons = new ArrayList<>();
            for (int day = 0; day < 7; day++) {
                for (JsonNode item : days.path(String.valueOf(day)).path("lessons")) {
                    lessons.add(new Lesson(
                            day,
                            toWeekNumber(item.path("week").asText("")),
                            item.path("name").asText(""),
                            item.path("subjectType").asText(""),
                            item.path("teacher").asText(""),
                            item.path("start_time").asText(""),
                            item.path("end_time").asText(""),
                            item.path("room").asText(""),
                            item.path("form").asText("")));
                }
            }
            return lessons;
        } catch (IOException | InterruptedException e) {
            throw new Exception("Не удалось получить расписание. Попробуйте позже.");
        }
    }

    private int toWeekNumber(String week) {
        if (week.equals("1")) {
            return 1;
        }
        if (week.equals("2")) {
            return 2;
        }
        return 0; // занятие каждую неделю
    }
}
