package dev.gazerah.jobpipe.ws;

import dev.gazerah.jobpipe.reminder.ReminderPayload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final SimpMessagingTemplate template;

    public NotificationService(SimpMessagingTemplate template) {
        this.template = template;
    }

    public void sendReminder(Long userId, ReminderPayload payload) {
        template.convertAndSendToUser(String.valueOf(userId), "/queue/reminders", payload);
    }
}
