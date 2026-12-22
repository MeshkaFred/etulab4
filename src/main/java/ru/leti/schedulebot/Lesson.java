package ru.leti.schedulebot;

/**
 * Одно занятие из расписания.
 */
public class Lesson {

    private final int day;          // 0 = понедельник, ..., 6 = воскресенье
    private final int week;         // 1 или 2 (0 = каждую неделю)
    private final String name;
    private final String type;      // Лек, Пр, Лаб
    private final String teacher;
    private final String startTime; // например "08:00"
    private final String endTime;
    private final String room;
    private final String form;      // standard, distant, online

    public Lesson(int day, int week, String name, String type, String teacher,
                  String startTime, String endTime, String room, String form) {
        this.day = day;
        this.week = week;
        this.name = name;
        this.type = type;
        this.teacher = teacher;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.form = form;
    }

    public int getDay() {
        return day;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    /** Проходит ли занятие на указанной неделе. */
    public boolean isOnWeek(int weekNumber) {
        return week == 0 || week == weekNumber;
    }

    /** Текст занятия для сообщения в Telegram. */
    public String toText() {
        String text = "🕗 " + startTime + "–" + endTime;
        if (type.equals("Лек")) {
            text += " · лекция";
        } else if (type.equals("Пр")) {
            text += " · практика";
        } else if (type.equals("Лаб")) {
            text += " · лабораторная";
        }
        text += "\n" + name;
        if (!teacher.isEmpty()) {
            text += "\n👤 " + teacher;
        }

        String place = "";
        if (!room.isEmpty()) {
            place = "ауд. " + room;
        }
        if (form.equals("distant")) {
            place += place.isEmpty() ? "дистанционно" : ", дистанционно";
        } else if (form.equals("online")) {
            place += place.isEmpty() ? "онлайн" : ", онлайн";
        }
        if (!place.isEmpty()) {
            text += "\n📍 " + place;
        }
        return text;
    }
}
