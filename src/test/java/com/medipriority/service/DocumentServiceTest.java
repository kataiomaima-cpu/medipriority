package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.MedicalDocumentDAO;
import com.medipriority.dto.UploadedFile;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.Patient;
import com.medipriority.util.BusinessRuleException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test unitaire : vérification des fichiers, stockage dans un dossier temporaire, permissions. */
@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock PatientGuard guard;
    @Mock ProfessionalGuard professionalGuard;
    @Mock MedicalDocumentDAO documentDao;
    @InjectMocks DocumentService service;

    @TempDir Path storage;

    private static final byte[] PDF = "%PDF-1.4 contenu de test".getBytes(StandardCharsets.UTF_8);
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

    @BeforeEach
    void useTemporaryStorage() {
        System.setProperty(DocumentService.STORAGE_DIR_PROPERTY, storage.toString());
    }

    @AfterEach
    void restoreStorage() {
        System.clearProperty(DocumentService.STORAGE_DIR_PROPERTY);
    }

    private String problemWith(String name, byte[] content) {
        return service.findFileProblem(List.of(new UploadedFile(name, content)));
    }

    // =================== Vérification des fichiers ===================

    @Test
    void acceptsPdfPngAndJpegWithTheRightContent() {
        assertNull(problemWith("ordonnance.pdf", PDF));
        assertNull(problemWith("radio.PNG", PNG));
        assertNull(problemWith("photo.jpg", JPEG));
        assertNull(problemWith("photo.jpeg", JPEG));
    }

    @Test
    void refusesUnauthorizedExtension() {
        assertNotNull(problemWith("programme.exe", PDF));
        assertNotNull(problemWith("sans-extension", PDF));
    }

    @Test
    void refusesFileWhoseContentDoesNotMatchItsExtension() {
        assertNotNull(problemWith("faux.pdf", "MZ... un programme".getBytes(StandardCharsets.UTF_8)));
        assertNotNull(problemWith("image.pdf", PNG));
    }

    @Test
    void refusesEmptyFile() {
        assertNotNull(problemWith("vide.pdf", new byte[0]));
    }

    @Test
    void refusesFileLargerThanTheLimit() {
        byte[] tooBig = new byte[(int) DocumentService.MAX_FILE_SIZE_BYTES + 1];
        System.arraycopy(PDF, 0, tooBig, 0, PDF.length);

        assertNotNull(problemWith("gros.pdf", tooBig));
    }

    @Test
    void refusesMoreFilesThanTheLimit() {
        List<UploadedFile> files = new ArrayList<>();
        for (int i = 0; i <= DocumentService.MAX_FILES_PER_REQUEST; i++) {
            files.add(new UploadedFile("doc" + i + ".pdf", PDF));
        }
        assertNotNull(service.findFileProblem(files));
        assertNull(service.findFileProblem(files.subList(0, DocumentService.MAX_FILES_PER_REQUEST)));
    }

    @Test
    void fileNameKeepsOnlyTheLastPartOfAPath() {
        assertEquals("passwd.pdf", DocumentService.cleanFileName("../../etc/passwd.pdf"));
        assertEquals("rapport.pdf", DocumentService.cleanFileName("C:\\Users\\lina\\rapport.pdf"));
        assertNull(DocumentService.cleanFileName(".."));
        assertNull(DocumentService.cleanFileName("   "));
        assertNull(DocumentService.cleanFileName(null));
    }

    // =================== Stockage ===================

    @Test
    void savedDocumentIsWrittenOutsideTheWarWithAUniqueName() throws IOException {
        AppointmentRequest request = new AppointmentRequest();

        MedicalDocument saved = service.saveDocument(request, new UploadedFile("../Mon ordonnance.pdf", PDF));

        ArgumentCaptor<MedicalDocument> captor = ArgumentCaptor.forClass(MedicalDocument.class);
        verify(documentDao).save(captor.capture());
        assertSame(saved, captor.getValue());
        assertEquals("Mon ordonnance.pdf", saved.getFileName());          // nom affiché (sans dossier)
        assertEquals("application/pdf", saved.getContentType());
        assertEquals((long) PDF.length, saved.getSizeBytes().longValue());
        assertSame(request, saved.getRequest());
        assertFalse(saved.getStoredPath().contains("/"));                  // seulement un nom UUID, pas de chemin
        assertFalse(saved.getStoredPath().contains("ordonnance"));
        assertTrue(Files.isRegularFile(storage.resolve(saved.getStoredPath())));
    }

    @Test
    void fileIsRemovedFromTheDiskWhenTheDatabaseSaveFails() throws IOException {
        doThrow(new RuntimeException("base indisponible")).when(documentDao).save(any(MedicalDocument.class));

        assertThrows(RuntimeException.class,
                () -> service.saveDocument(new AppointmentRequest(), new UploadedFile("a.pdf", PDF)));

        try (Stream<Path> files = Files.list(storage)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void storedPathOutsideTheStorageFolderIsRefused() {
        MedicalDocument malicious = new MedicalDocument();
        malicious.setStoredPath("../../etc/passwd");
        MedicalDocument absolute = new MedicalDocument();
        absolute.setStoredPath("/etc/passwd");

        assertThrows(BusinessRuleException.class, () -> service.getFilePath(malicious));
        assertThrows(BusinessRuleException.class, () -> service.getFilePath(absolute));
    }

    // =================== Permissions ===================

    @Test
    void patientOpensOwnDocument() {
        Patient patient = new Patient();
        patient.setId(10L);
        MedicalDocument document = new MedicalDocument();
        when(guard.requirePatient(1L)).thenReturn(patient);
        when(documentDao.findByIdAndPatient(9L, 10L)).thenReturn(document);

        assertSame(document, service.getDocumentForPatient(1L, 9L));
    }

    @Test
    void patientCannotOpenTheDocumentOfAnotherPatient() {
        Patient patient = new Patient();
        patient.setId(10L);
        when(guard.requirePatient(1L)).thenReturn(patient);
        when(documentDao.findByIdAndPatient(9L, 10L)).thenReturn(null);   // le document 9 appartient à un autre patient

        assertThrows(BusinessRuleException.class, () -> service.getDocumentForPatient(1L, 9L));
    }

    @Test
    void professionalCanOpenADocumentOfModuleBIntegration() {
        MedicalDocument document = new MedicalDocument();
        when(documentDao.find(9L)).thenReturn(document);

        assertSame(document, service.getDocumentForProfessional(2L, 9L));
        verify(professionalGuard).requireProfessional(2L);
    }
}
