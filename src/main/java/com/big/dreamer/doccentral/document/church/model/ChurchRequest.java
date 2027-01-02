package com.big.dreamer.doccentral.document.church.model;

import com.big.dreamer.doccentral.document.carsale.model.LegalAgentDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ChurchRequest(
        @NotNull Mode mode,
        @NotNull @Valid LegalAgentDetails notary,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 80) String abbreviation,
        @Size(max = 350) String address,
        @Valid Place domicile,
        @NotNull @Valid Meeting meeting,
        @NotNull @Valid Issuance issuance,
        @Valid Issuance applicationIssuance,
        @Valid Issuance rosterIssuance,
        @NotEmpty @Size(max = 500) List<@NotNull @Valid Member> members,
        @NotEmpty @Size(max = 40) List<@NotNull @Valid BoardSeat> board,
        @Valid Statutes statutes,
        @Valid Publication publication,
        @NotNull @Valid Filing filing) {

    public enum Mode { FOUNDATION, ELECTION }
    public enum Output { DOSSIER, APPLICATION, CERTIFICATE, STATUTES, ROSTER, ROSTER_APPLICATION }

    public record Place(@NotBlank @Size(max = 100) String department,
                        @NotBlank @Size(max = 100) String municipality,
                        @NotBlank @Size(max = 100) String district) {}

    public record Meeting(@NotNull @Valid Place place, @NotNull LocalDate date, @NotNull LocalTime time,
                          @NotBlank @Size(max = 60) String actNumber, @NotBlank @Size(max = 80) String folios,
                          @Size(max = 350) String venue, @Size(max = 120) String book,
                          @Size(max = 120) String agreement, @Size(max = 24) String session,
                          @Min(1) @Max(2) Integer call, @Positive Integer attendance,
                          @Positive Integer quorumRequired,
                          @Positive Integer votes, @Size(max = 800) String electionRequirements,
                          @Size(max = 120) String platform, Boolean hasRecording,
                          LocalDate termStart, LocalDate termEnd) {}

    public record Issuance(@NotNull @Valid Place place, @NotNull LocalDate date) {}

    public record Member(@NotBlank @Size(max = 200) String name,
                         @NotBlank @Size(max = 40) String identity,
                         @NotBlank @Size(max = 35) String identityType,
                         @NotBlank @Size(max = 80) String nationality,
                         @Min(1) @Max(130) Integer age, @Size(max = 100) String occupation,
                         @Valid Place domicile, boolean founder, @Size(max = 180) String signature,
                         boolean knownByNotary) {}

    public record BoardSeat(@NotBlank @Size(max = 100) String title,
                            @NotBlank @Size(max = 40) String identity,
                            boolean representative, boolean certifier,
                            @Size(max = 1000) String duties) {}

    public record Statutes(@NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 800) String> purposes,
                           boolean branches, @Min(1) @Max(20) int termYears,
                           @Positive int quorum, boolean reelection) {}

    public record Publication(@NotBlank @Size(max = 40) String agreement,
                              @NotBlank @Size(max = 30) String gazetteNumber,
                              @NotBlank @Size(max = 30) String volume,
                              @NotNull LocalDate date, LocalDate amendmentDate) {}

    public record Filing(@NotBlank @Email @Size(max = 160) String email,
                         boolean inPerson, boolean includeRoster,
                         boolean requestRecognized, boolean certificateRecognized, boolean rosterRecognized,
                         @Size(max = 200) String authorizedName,
                         @Size(max = 40) String authorizedIdentity,
                         @NotNull Boolean hasInterestedParties,
                         @NotNull @Size(max = 40) List<@NotNull @Valid InterestedParty> interestedParties,
                         @Size(max = 150) String correctionReference) {}

    public record InterestedParty(@NotBlank @Size(max = 200) String name,
                                  @NotNull @Valid Place domicile,
                                  @NotBlank @Email @Size(max = 160) String email) {}
}
