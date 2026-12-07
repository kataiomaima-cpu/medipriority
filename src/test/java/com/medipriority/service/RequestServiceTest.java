package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dao.MedicalDocumentDAO;
import com.medipriority.dao.RequestDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.dto.UploadedFile;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.Patient;
import com.medipriority.entity.RequestStatus;
import com.medipriority.entity.Specialty;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.ValidationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test unitaire avec Mockito : création et consultation des demandes. Les DAO et DocumentService sont simulés. */
@ExtendWith(MockitoExtension.class)
class RequestServiceTest {

    @Mock PatientGuard guard;
    @Mock RequestDAO requestDao;
    @Mock MedicalDocumentDAO documentDao;
    @Mock SpecialtyDAO specialtyDao;
    @Mock AppointmentDAO appointmentDao;
    @Mock DocumentService documentService;
    @InjectMocks RequestService service;

    private static final Long USER_ID = 1L;
    private Patient patient;
    private Specialty cardiology;
    private final String validReason = "Douleurs thoraciques à l'effort depuis deux semaines.";

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setId(10L);   // Patient.id (10) est différent de User.id (1)
        cardiology = new Specialty();
        cardiology.setId(5L);
    }

    private void loggedInAsPatient() {
        when(guard.requirePatient(USER_ID)).thenReturn(patient);
    }

    // =================== Création ===================

    @Test
    void validRequestIsSavedWithInitialStatusSubmitted() {
        loggedInAsPatient();
        when(specialtyDao.find(5L)).thenReturn(cardiology);

        service.createRequest(USER_ID, 5L, "  " + validReason + "  ", List.of());

        ArgumentCaptor<AppointmentRequest> captor = ArgumentCaptor.forClass(AppointmentRequest.class);
        verify(requestDao).save(captor.capture());
        AppointmentRequest saved = captor.getValue();
        assertEquals(RequestStatus.SUBMITTED, saved.getStatus());   // statut initial imposé par le service
        assertSame(patient, saved.getPatient());                     // le patient connecté
        assertSame(cardiology, saved.getSpecialty());
        assertEquals(validReason, saved.getReason());                // espaces retirés
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void validRequestSavesEachDocument() {
        loggedInAsPatient();
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        UploadedFile file1 = new UploadedFile("a.pdf", new byte[] {1});
        UploadedFile file2 = new UploadedFile("b.pdf", new byte[] {2});

        service.createRequest(USER_ID, 5L, validReason, List.of(file1, file2));

        verify(documentService).saveDocument(any(AppointmentRequest.class), eq(file1));
        verify(documentService).saveDocument(any(AppointmentRequest.class), eq(file2));
    }

    @Test
    void incompleteRequestIsRefusedAndNothingIsSaved() {
        loggedInAsPatient();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createRequest(USER_ID, null, "   ", List.of()));

        assertTrue(e.getErrors().containsKey("specialty"));
        assertTrue(e.getErrors().containsKey("reason"));
        verify(requestDao, never()).save(any());
    }

    @Test
    void unknownSpecialtyIsRefused() {
        loggedInAsPatient();
        when(specialtyDao.find(99L)).thenReturn(null);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createRequest(USER_ID, 99L, validReason, List.of()));

        assertTrue(e.getErrors().containsKey("specialty"));
        verify(requestDao, never()).save(any());
    }

    @Test
    void reasonLongerThan1000CharactersIsRefused() {
        loggedInAsPatient();
        when(specialtyDao.find(5L)).thenReturn(cardiology);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createRequest(USER_ID, 5L, "x".repeat(1001), List.of()));

        assertTrue(e.getErrors().containsKey("reason"));
    }

    @Test
    void invalidFileMakesTheWholeRequestRefused() {
        loggedInAsPatient();
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        List<UploadedFile> files = List.of(new UploadedFile("virus.exe", new byte[] {1}));
        when(documentService.findFileProblem(files)).thenReturn("Le fichier « virus.exe » n'est pas autorisé.");

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createRequest(USER_ID, 5L, validReason, files));

        assertTrue(e.getErrors().containsKey("documents"));
        verify(requestDao, never()).save(any());
    }

    @Test
    void filesAlreadyWrittenAreDeletedWhenASecondDocumentFails() {
        loggedInAsPatient();
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        UploadedFile file1 = new UploadedFile("a.pdf", new byte[] {1});
        UploadedFile file2 = new UploadedFile("b.pdf", new byte[] {2});
        MedicalDocument savedDocument = new MedicalDocument();
        when(documentService.saveDocument(any(AppointmentRequest.class), eq(file1))).thenReturn(savedDocument);
        when(documentService.saveDocument(any(AppointmentRequest.class), eq(file2)))
                .thenThrow(new BusinessRuleException("Disque plein"));

        assertThrows(BusinessRuleException.class,
                () -> service.createRequest(USER_ID, 5L, validReason, List.of(file1, file2)));

        // nettoyage : le fichier du premier document est supprimé du disque
        verify(documentService).deleteStoredFiles(argThat(list -> list.size() == 1 && list.get(0) == savedDocument));
    }

    // =================== Consultation ===================

    @Test
    void patientCannotOpenTheRequestOfAnotherPatient() {
        loggedInAsPatient();
        when(requestDao.findByIdAndPatient(50L, 10L)).thenReturn(null);   // la demande 50 appartient à quelqu'un d'autre

        assertThrows(BusinessRuleException.class, () -> service.getMyRequest(USER_ID, 50L));
        // la recherche est toujours limitée au patient connecté (Patient.id = 10)
        verify(requestDao).findByIdAndPatient(50L, 10L);
    }

    @Test
    void documentsAndAppointmentOfAnotherPatientAreRefusedToo() {
        loggedInAsPatient();
        when(requestDao.findByIdAndPatient(50L, 10L)).thenReturn(null);

        assertThrows(BusinessRuleException.class, () -> service.getDocuments(USER_ID, 50L));
        assertThrows(BusinessRuleException.class, () -> service.getAppointment(USER_ID, 50L));
        verifyNoInteractions(documentDao, appointmentDao);
    }

    @Test
    void patientOpensOwnRequestWithItsAppointment() {
        loggedInAsPatient();
        AppointmentRequest request = new AppointmentRequest();
        request.setId(7L);
        Appointment appointment = new Appointment();
        when(requestDao.findByIdAndPatient(7L, 10L)).thenReturn(request);
        when(appointmentDao.findByRequest(7L)).thenReturn(appointment);

        assertSame(request, service.getMyRequest(USER_ID, 7L));
        assertSame(appointment, service.getAppointment(USER_ID, 7L));
    }

    @Test
    void myRequestsAreReadForTheConnectedPatientOnly() {
        loggedInAsPatient();
        List<AppointmentRequest> mine = List.of(new AppointmentRequest(), new AppointmentRequest());
        when(requestDao.findByPatient(10L, null, 0)).thenReturn(mine);

        assertSame(mine, service.getMyRequests(USER_ID, null));
    }

    @Test
    void myRequestsCanBeFilteredByStatus() {
        loggedInAsPatient();
        List<AppointmentRequest> reviewed = List.of(new AppointmentRequest());
        when(requestDao.findByPatient(10L, RequestStatus.UNDER_REVIEW, 0)).thenReturn(reviewed);

        assertSame(reviewed, service.getMyRequests(USER_ID, RequestStatus.UNDER_REVIEW));
    }
}
