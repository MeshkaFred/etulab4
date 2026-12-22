package ru.leti.schedulebot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Логика расписания: выбирает нужные занятия и собирает текст ответа.
 */
public class ScheduleService {

    // Неделя, в которую попадает эта дата, считается первой.
    private static final LocalDate SEMESTER_START = LocalDate.of(2026, 9, 1);
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String[] DAY_NAMES = {
            "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};

    private final EtuClient client = new EtuClient();

    /** Номер недели (1 или 2) для даты. */
    public int weekOf(LocalDate date) {
        LocalDate firstMonday = SEMESTER_START.with(DayOfWeek.MONDAY);
        LocalDate monday = date.with(DayOfWeek.MONDAY);
        long weeks = ChronoUnit.WEEKS.between(firstMonday, monday);
        return (int) Math.floorMod(weeks, 2L) + 1;
    }

    /** Ближайшее занятие (уже идущее или ещё не начавшееся). */
    public String nearLesson(String group) throws Exception {
        List<Lesson> all = client.loadLessons(group);
        LocalDateTime now = LocalDateTime.now(ZONE);

        // Ищем в ближайшие 14 дней
        for (int i = 0; i < 14; i++) {
            LocalDate date = now.toLocalDate().plusDays(i);
            int day = date.getDayOfWeek().getValue() - 1;
            int week = weekOf(date);

            for (Lesson lesson : lessonsOf(all, day, week)) {
                LocalDateTime end = date.atTime(LocalTime.parse(lesson.getEndTime()));
                if (end.isAfter(now)) {
                    return "Ближайшее занятие:\n"
                            + DAY_NAMES[day] + ", " + date.format(DATE_FORMAT) + ", неделя " + week
                            + "\n\n" + lesson.toText();
                }
            }
        }
        return "Ближайших занятий не найдено.";
    }

    /** Расписание на завтра. Если завтра воскресенье, показываем понедельник. */
    public String tomorrow(String group) throws Exception {
        List<Lesson> all = client.loadLessons(group);
        LocalDate date = LocalDate.now(ZONE).plusDays(1);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        int day = date.getDayOfWeek().getValue() - 1;
        return dayText(all, day, weekOf(date), date.format(DATE_FORMAT));
    }

    /** Расписание на один день недели (0 = понедельник) для заданной недели. */
    public String day(String group, int day, int week) throws Exception {
        List<Lesson> all = client.loadLessons(group);
        return dayText(all, day, week, null);
    }

    /** Расписание на всю неделю: по одному сообщению на каждый день с занятиями. */
    public List<String> week(String group, int week) throws Exception {
        List<Lesson> all = client.loadLessons(group);
        List<String> result = new ArrayList<>();
        for (int day = 0; day < 7; day++) {
            if (!lessonsOf(all, day, week).isEmpty()) {
                result.add(dayText(all, day, week, null));
            }
        }
        if (result.isEmpty()) {
            result.add("На неделе " + week + " занятий нет.");
        }
        return result;
    }

    // Текст одного дня. date может быть null.
    private String dayText(List<Lesson> all, int day, int week, String date) {
        String text = DAY_NAMES[day];
        if (date != null) {
            text += ", " + date;
        }
        text += ", неделя " + week;

        List<Lesson> lessons = lessonsOf(all, day, week);
        if (lessons.isEmpty()) {
            return text + "\n\nЗанятий нет 🎉";
        }
        for (Lesson lesson : lessons) {
            text += "\n\n" + lesson.toText();
        }
        return text;
    }

    // Занятия нужного дня и недели, отсортированные по времени начала.
    private List<Lesson> lessonsOf(List<Lesson> all, int day, int week) {
        List<Lesson> result = new ArrayList<>();
        for (Lesson lesson : all) {
            if (lesson.getDay() == day && lesson.isOnWeek(week)) {
                result.add(lesson);
            }
        }
        // Время вида "08:00" правильно сравнивается как строка
        result.sort((a, b) -> a.getStartTime().compareTo(b.getStartTime()));
        return result;
    }
}
