package com.citytracker.dto;

import com.citytracker.validation.ValidDocumentType;
import com.citytracker.validation.ValidHttpUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class DocumentUploadRequest {

    @NotBlank(message = "City is required.")
    @Size(
            max = 100,
            message = "City must not exceed 100 characters."
    )
    private String city;

    @NotNull(message = "Meeting date is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate meetingDate;

    @NotBlank(message = "Official URL is required.")
    @Size(
            max = 2048,
            message = "Official URL must not exceed 2048 characters."
    )
    @ValidHttpUrl(
            message = "Official URL must be a valid HTTP or HTTPS URL."
    )
    private String officialUrl;

    @NotBlank(message = "Document type is required.")
    @ValidDocumentType
    private String documentType;

    private String stableSourceId;

    @ValidHttpUrl(message = "Meeting source URL must be a valid HTTP or HTTPS URL.")
    private String meetingSourceUrl;

    @NotNull(message = "PDF file is required.")
    private MultipartFile file;

    @AssertTrue(message = "A stable source ID or meeting source URL is required.")
    public boolean isMeetingIdentityProvided() {
        return (stableSourceId != null && !stableSourceId.isBlank())
                || (meetingSourceUrl != null && !meetingSourceUrl.isBlank());
    }
}
