package dev.livingvillages;

record Schedule(int wake, int hours, int bedtime, int efficiency) {
    enum Activity { SLEEP, WORK, LEISURE }

    Schedule {
        if (wake < 7 || wake > 9 || hours < 6 || hours > 10 || bedtime < wake + hours
            || bedtime > 24 || efficiency < 80 || efficiency > 100) {
            throw new IllegalArgumentException("Invalid worker schedule");
        }
    }

    Activity at(long time) {
        int hour = (Math.floorMod(time, 24000) / 1000 + 6) % 24;
        if (hour < wake || hour >= bedtime) return Activity.SLEEP;
        return hour < wake + hours ? Activity.WORK : Activity.LEISURE;
    }
}
