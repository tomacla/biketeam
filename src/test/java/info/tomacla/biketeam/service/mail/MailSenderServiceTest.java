package info.tomacla.biketeam.service.mail;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class MailSenderServiceTest {

    private JavaMailSender sender;
    private MailSenderService service;

    @BeforeEach
    void setUp() {
        sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        service = new MailSenderService();
        ReflectionTestUtils.setField(service, "emailSender", sender);
        ReflectionTestUtils.setField(service, "username", "user");
        ReflectionTestUtils.setField(service, "fromEmail", "no-reply@example.org");
        ReflectionTestUtils.setField(service, "siteName", "Site");
        ReflectionTestUtils.setField(service, "maxRecipients", 40);
    }

    @Test
    void hiddenRecipientsAreSplitInBatches() throws Exception {
        final Set<String> recipients = recipients(148);

        service.sendHiddenly(null, recipients, "Sortie", "contenu", null);

        final ArgumentCaptor<MimeMessage> messages = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender, times(4)).send(messages.capture());
        final Set<String> reached = new TreeSet<>();
        int total = 0;
        for (MimeMessage message : messages.getAllValues()) {
            final var bcc = message.getRecipients(Message.RecipientType.BCC);
            assertTrue(bcc.length <= 40);
            assertEquals("no-reply@example.org", message.getRecipients(Message.RecipientType.TO)[0].toString());
            Arrays.stream(bcc).forEach(address -> reached.add(address.toString()));
            total += bcc.length;
        }
        assertEquals(148, total);
        assertEquals(new TreeSet<>(recipients), reached);
    }

    @Test
    void aFailingBatchDoesNotPreventTheNextOnesButIsReported() {
        doThrow(new MailSendException("451")).doNothing().when(sender).send(any(MimeMessage.class));

        final RuntimeException e = assertThrows(RuntimeException.class,
                () -> service.sendHiddenly(null, recipients(100), "Sortie", "contenu", null));

        verify(sender, times(3)).send(any(MimeMessage.class));
        assertTrue(e.getMessage().contains("1 of 3"), e.getMessage());
    }

    private Set<String> recipients(int count) {
        return IntStream.range(0, count).mapToObj(i -> "user" + i + "@example.org").collect(Collectors.toSet());
    }

}
