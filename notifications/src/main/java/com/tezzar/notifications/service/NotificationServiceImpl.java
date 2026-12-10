package com.tezzar.notifications.service;

import com.tezzar.notifications.channel.NotificationMessage;
import com.tezzar.notifications.channel.NotificationSender;
import com.tezzar.notifications.client.SecurityCustomerProfileClient;
import com.tezzar.notifications.client.dto.ApiResponse;
import com.tezzar.notifications.client.dto.CustomerNotificationContact;
import com.tezzar.notifications.domain.NotificationEventInbox;
import com.tezzar.notifications.domain.NotificationLog;
import com.tezzar.notifications.domain.NotificationRule;
import com.tezzar.notifications.domain.NotificationTemplate;
import com.tezzar.notifications.domain.enums.LoanEventType;
import com.tezzar.notifications.domain.enums.NotificationChannel;
import com.tezzar.notifications.domain.enums.NotificationStatus;
import com.tezzar.notifications.kafka.LifecycleEventEnvelope;
import com.tezzar.notifications.kafka.LifecycleEventMapper;
import com.tezzar.notifications.kafka.LoanEventMessage;
import com.tezzar.notifications.repository.NotificationEventInboxRepository;
import com.tezzar.notifications.repository.NotificationLogRepository;
import com.tezzar.notifications.repository.NotificationRuleRepository;
import com.tezzar.notifications.repository.NotificationTemplateRepository;
import com.tezzar.notifications.template.TemplateEngine;
import com.tezzar.notifications.template.TemplateVariableBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationTemplateRepository templateRepository;
    private final NotificationRuleRepository ruleRepository;
    private final NotificationLogRepository logRepository;
    private final NotificationEventInboxRepository inboxRepository;
    private final LifecycleEventMapper eventMapper;
    private final SecurityCustomerProfileClient customerProfileClient;
    private final TemplateEngine templateEngine;
    private final TemplateVariableBuilder variableBuilder;
    private final List<NotificationSender> channels;

    @Override
    public void processEvent(LifecycleEventEnvelope envelope) {
        if (envelope.eventId() == null || envelope.eventId().isBlank()) {
            throw new IllegalArgumentException("Loan event must include an eventId");
        }
        if (isAlreadyProcessed(envelope)) {
            return;
        }

        LoanEventMessage event = eventMapper.map(envelope).orElse(null);
        if (event == null) {
            markProcessed(envelope.eventId());
            log.debug("No notification mapping for lending event type={}", envelope.eventType());
            return;
        }

        CustomerNotificationContact contact = loadContact(event.customerId());
        Map<String, String> variables = variableBuilder.buildFrom(event);
        if (event.eventType() == LoanEventType.CUSTOMER_STATEMENT_GENERATED) {
            dispatchStatementToPreferredChannel(envelope.eventId(), event, contact, variables);
            markProcessed(envelope.eventId());
            return;
        }
        List<NotificationRule> rules = ruleRepository.findByEventTypeAndEnabledTrue(event.eventType());
        for (NotificationRule rule : rules) {
            if (!matches(rule, event, contact)) {
                continue;
            }
            templateRepository.findByEventTypeAndChannelAndActiveTrue(event.eventType(), rule.getChannel())
                    .ifPresent(template -> dispatch(envelope.eventId(), event, contact, template, variables, rule.getChannel()));
        }
        markProcessed(envelope.eventId());
    }

    private void dispatchStatementToPreferredChannel(String sourceEventId, LoanEventMessage event,
                                                    CustomerNotificationContact contact, Map<String, String> variables) {
        if (!contact.consolidatedStatementNotificationsEnabled()) {
            log.debug("Skipping statement event {} because consolidated statement notifications are disabled", sourceEventId);
            return;
        }

        NotificationChannel channel;
        try {
            channel = NotificationChannel.valueOf(contact.statementNotificationChannel());
        } catch (RuntimeException exception) {
            log.warn("Skipping statement event {} because customer preference channel is invalid", sourceEventId);
            return;
        }
        templateRepository.findByEventTypeAndChannelAndActiveTrue(event.eventType(), channel)
                .ifPresent(template -> dispatch(sourceEventId, event, contact, template, variables, channel));
    }

    private boolean isAlreadyProcessed(LifecycleEventEnvelope envelope) {
        return inboxRepository.findByEventId(envelope.eventId())
                .map(inbox -> inbox.getProcessedAt() != null)
                .orElseGet(() -> createInbox(envelope));
    }

    private boolean createInbox(LifecycleEventEnvelope envelope) {
        try {
            inboxRepository.saveAndFlush(NotificationEventInbox.builder()
                    .eventId(envelope.eventId())
                    .eventType(envelope.eventType())
                    .receivedAt(LocalDateTime.now())
                    .build());
            return false;
        } catch (DataIntegrityViolationException duplicate) {
            return inboxRepository.findByEventId(envelope.eventId())
                    .map(inbox -> inbox.getProcessedAt() != null)
                    .orElseThrow(() -> duplicate);
        }
    }

    private void markProcessed(String eventId) {
        inboxRepository.findByEventId(eventId).ifPresent(inbox -> {
            inbox.setProcessedAt(LocalDateTime.now());
            inboxRepository.save(inbox);
        });
    }

    private CustomerNotificationContact loadContact(String customerId) {
        ApiResponse<CustomerNotificationContact> response = customerProfileClient.getNotificationContact(customerId);
        if (response == null || response.result() == null) {
            throw new IllegalStateException("Security returned no notification contact for customer " + customerId);
        }
        return response.result();
    }

    private boolean matches(NotificationRule rule, LoanEventMessage event, CustomerNotificationContact contact) {
        return (rule.getProductId() == null || rule.getProductId().equals(event.productId()))
                && (rule.getCustomerSegment() == null
                || rule.getCustomerSegment().equalsIgnoreCase(contact.customerSegment()));
    }

    private void dispatch(String sourceEventId, LoanEventMessage event, CustomerNotificationContact contact,
                          NotificationTemplate template, Map<String, String> variables,
                          NotificationChannel channel) {
        String subject = templateEngine.resolve(template.getSubject(), variables);
        String body = templateEngine.resolve(template.getBody(), variables);
        List<String> recipients = recipientsFor(channel, contact);
        if (recipients.isEmpty()) {
            recordSkipped(sourceEventId, event, channel, subject, body,
                    "Customer has no enabled " + channel + " recipient");
            return;
        }
        for (String recipient : recipients) {
            deliver(sourceEventId, event, channel, recipient, subject, body);
        }
    }

    private List<String> recipientsFor(NotificationChannel channel, CustomerNotificationContact contact) {
        return switch (channel) {
            case EMAIL -> contact.emailNotificationsEnabled() && hasText(contact.email())
                    ? List.of(contact.email()) : List.of();
            case SMS -> contact.smsNotificationsEnabled() && hasText(contact.phoneNumber())
                    ? List.of(contact.phoneNumber()) : List.of();
            case PUSH -> contact.pushNotificationsEnabled() && contact.deviceTokens() != null
                    ? contact.deviceTokens().stream().filter(this::hasText).distinct().toList() : List.of();
        };
    }

    private void deliver(String sourceEventId, LoanEventMessage event, NotificationChannel channel,
                         String recipient, String subject, String body) {
        NotificationLog entry = logRepository.findBySourceEventIdAndChannelAndRecipient(sourceEventId, channel, recipient)
                .orElseGet(() -> NotificationLog.builder()
                        .loanId(event.loanId())
                        .customerId(event.customerId())
                        .eventType(event.eventType())
                        .channel(channel)
                        .recipient(recipient)
                        .subject(subject)
                        .body(body)
                        .sourceEventId(sourceEventId)
                        .status(NotificationStatus.PENDING)
                        .build());
        if (entry.getStatus() == NotificationStatus.SENT) {
            return;
        }

        LocalDateTime attemptAt = LocalDateTime.now();
        entry.setDeliveryAttemptCount(entry.getDeliveryAttemptCount() + 1);
        entry.setLastAttemptAt(attemptAt);
        entry.setNextRetryAt(attemptAt.plusSeconds(1));
        entry.setStatus(NotificationStatus.PENDING);
        logRepository.saveAndFlush(entry);

        NotificationSender sender = channels.stream()
                .filter(candidate -> candidate.supportedChannel() == channel)
                .findFirst()
                .orElse(null);
        if (sender == null) {
            entry.setStatus(NotificationStatus.SKIPPED);
            entry.setFailureReason("No channel implementation found for: " + channel);
            entry.setNextRetryAt(null);
            logRepository.save(entry);
            return;
        }

        try {
            sender.send(new NotificationMessage(event.loanId(), event.customerId(), recipient, subject, body));
            entry.setStatus(NotificationStatus.SENT);
            entry.setFailureReason(null);
            entry.setNextRetryAt(null);
            entry.setSentAt(LocalDateTime.now());
            logRepository.save(entry);
        } catch (RuntimeException exception) {
            entry.setStatus(NotificationStatus.FAILED);
            entry.setFailureReason(trimFailureReason(exception.getMessage()));
            logRepository.saveAndFlush(entry);
            throw exception;
        }
    }

    private void recordSkipped(String sourceEventId, LoanEventMessage event, NotificationChannel channel,
                               String subject, String body, String reason) {
        NotificationLog entry = NotificationLog.builder()
                .loanId(event.loanId())
                .customerId(event.customerId())
                .eventType(event.eventType())
                .channel(channel)
                .subject(subject)
                .body(body)
                .sourceEventId(sourceEventId)
                .status(NotificationStatus.SKIPPED)
                .failureReason(reason)
                .deliveryAttemptCount(0)
                .build();
        logRepository.save(entry);
    }

    private String trimFailureReason(String message) {
        if (message == null) {
            return "Delivery failed";
        }
        return message.length() <= 255 ? message : message.substring(0, 255);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public NotificationTemplate createTemplate(NotificationTemplate template) {
        return templateRepository.save(template);
    }

    @Override
    public NotificationTemplate updateTemplate(String id, NotificationTemplate updated) {
        NotificationTemplate existing = findTemplateById(id);
        existing.setSubject(updated.getSubject());
        existing.setBody(updated.getBody());
        existing.setActive(updated.getActive());
        return templateRepository.save(existing);
    }

    @Override
    public NotificationTemplate findTemplateById(String id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found with id: " + id));
    }

    @Override
    public List<NotificationTemplate> findAllTemplates() {
        return templateRepository.findAll();
    }

    @Override
    public List<NotificationTemplate> findTemplatesByEventType(LoanEventType eventType) {
        return templateRepository.findByEventType(eventType);
    }

    @Override
    public void deleteTemplate(String id) {
        NotificationTemplate template = findTemplateById(id);
        template.setActive(false);
        templateRepository.save(template);
    }
}
