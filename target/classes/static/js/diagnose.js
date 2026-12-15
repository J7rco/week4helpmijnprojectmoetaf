function getPatientIDFromDiagnoseURL() {
    return getParamFromURL("patientID") || sessionStorage.getItem("selectedPatientID");
}

function getDiagnoseIDFromURL() {
    return getParamFromURL("diagnoseID");
}

function terugNaarPatient() {
    const patientID = document.getElementById("inputDiagnosePatientID")?.value || getPatientIDFromDiagnoseURL();
    if (patientID) {
        window.location.href = "/html/patient.html?patientID=" + encodeURIComponent(patientID);
    } else {
        window.location.href = "/html/patientlijst.html";
    }
}

function showDiagnoseAlert(containerId, message, type) {
    const container = document.getElementById(containerId);
    if (!container) return;

    const alert = document.createElement("div");
    alert.className = "alert alert-" + type + " alert-dismissible";
    alert.setAttribute("role", "alert");

    const text = document.createElement("div");
    text.textContent = message;
    alert.appendChild(text);

    const close = document.createElement("button");
    close.type = "button";
    close.className = "btn-close";
    close.setAttribute("data-bs-dismiss", "alert");
    close.setAttribute("aria-label", "Sluiten");
    alert.appendChild(close);

    container.appendChild(alert);
}

function laadDiagnoseFormulier(callback) {
    $("#diagnose-details-form").load("/html/diagnoseformulier.html", function (response, status) {
        if (status === "error") {
            console.error("diagnoseformulier.html kon niet worden geladen");
            displayAlert("diagnose_alert", "Formulier kon niet worden geladen.", "danger");
            return;
        }
        if (typeof callback === "function") {
            callback();
        }
    });
}

function initDiagnosePagina() {
    const diagnoseID = getDiagnoseIDFromURL();
    const patientID = getPatientIDFromDiagnoseURL();

    laadDiagnoseFormulier(function () {
        if (patientID) {
            document.getElementById("inputDiagnosePatientID").value = patientID;
        }

        const storedZorgverlenerId = sessionStorage.getItem("zorgverlenerID") || sessionStorage.getItem("artsID");
        if (storedZorgverlenerId && document.getElementById("inputZorgverlenerID")) {
            document.getElementById("inputZorgverlenerID").value = storedZorgverlenerId;
        }

        if (diagnoseID) {
            document.getElementById("diagnosePaginaTitel").textContent = "Diagnose bewerken";
            document.getElementById("btnVerwijderDiagnose").classList.remove("d-none");
            laadDiagnoseDetails(diagnoseID);
        } else {
            document.getElementById("diagnosePaginaTitel").textContent = "Nieuwe diagnose toevoegen";
            if (!patientID) {
                displayAlert("diagnose_alert", "Geen patiëntnummer gevonden om diagnose aan te koppelen.", "danger");
            }
        }
    });
}

function laadDiagnoseDetails(diagnoseID) {
    $.getJSON("/diagnose/get/" + encodeURIComponent(diagnoseID), function (result) {
        const d = result.diagnose_by_pk || (Array.isArray(result.diagnose) ? result.diagnose[0] : null);
        if (!d) {
            displayAlert("diagnose_alert", "Diagnose niet gevonden.", "danger");
            return;
        }

        document.getElementById("inputDiagnoseID").value = d.diagnose_id ?? "";
        document.getElementById("inputDiagnosePatientID").value = d.patient_id ?? "";
        stelDiagnosenaamIn(d.diagnosenaam ?? "");
        document.getElementById("inputDiagnosedatum").value = d.diagnosedatum ?? "";
        document.getElementById("inputDiagnosestatus").value = d.diagnosestatus ?? "";
        document.getElementById("inputAandoeningOfGesteldheid").value = d.aandoening_of_gesteldheid ?? "";
        document.getElementById("inputWijzeVanVaststellen").value = d.wijze_van_vaststellen ?? "";
        document.getElementById("inputNadereSpecificatie").value = d.nadere_specificatie_diagnosenaam ?? "";
        document.getElementById("inputIsComplicatie").value = String(Boolean(d.is_complicatie));
        document.getElementById("inputZorgverlenerID").value = d.zorgverlener_id ?? "";
        document.getElementById("inputDiagnoseToelichting").value = d.toelichting ?? "";
    }).fail(function () {
        displayAlert("diagnose_alert", "Diagnosegegevens konden niet worden geladen.", "danger");
    });
}

function stelDiagnosenaamIn(naam) {
    document.getElementById("inputDiagnosenaam").value = naam;
    const weergave = document.getElementById("diagnosenaamWeergave");
    weergave.textContent = naam || "Nog geen diagnose geselecteerd";
    weergave.classList.toggle("text-muted", !naam);
}

function leesDiagnoseFormulier() {
    const patientIdRaw = document.getElementById("inputDiagnosePatientID").value || getPatientIDFromDiagnoseURL();
    const zorgverlenerRaw = document.getElementById("inputZorgverlenerID").value
        || sessionStorage.getItem("zorgverlenerID")
        || sessionStorage.getItem("artsID");

    return {
        diagnose_id: parseInt(document.getElementById("inputDiagnoseID").value, 10) || null,
        diagnosenaam: replaceEmptyStrWithNull(document.getElementById("inputDiagnosenaam").value),
        diagnosedatum: replaceEmptyStrWithNull(document.getElementById("inputDiagnosedatum").value),
        diagnosestatus: replaceEmptyStrWithNull(document.getElementById("inputDiagnosestatus").value),
        aandoening_of_gesteldheid: replaceEmptyStrWithNull(document.getElementById("inputAandoeningOfGesteldheid").value),
        wijze_van_vaststellen: replaceEmptyStrWithNull(document.getElementById("inputWijzeVanVaststellen").value),
        nadere_specificatie_diagnosenaam: replaceEmptyStrWithNull(document.getElementById("inputNadereSpecificatie").value),
        is_complicatie: document.getElementById("inputIsComplicatie").value === "true",
        toelichting: replaceEmptyStrWithNull(document.getElementById("inputDiagnoseToelichting").value),
        patient_id: patientIdRaw ? parseInt(patientIdRaw, 10) : null,
        zorgverlener_id: zorgverlenerRaw ? parseInt(zorgverlenerRaw, 10) : null
    };
}

function opslaanDiagnose() {
    const diagnose = leesDiagnoseFormulier();
    const isBestaand = Boolean(diagnose.diagnose_id);

    if (!diagnose.patient_id) {
        displayAlert("diagnose_alert", "Patiënt-ID ontbreekt.", "danger");
        return;
    }
    if (!diagnose.diagnosenaam || !diagnose.diagnosedatum) {
        displayAlert("diagnose_alert", "Vul ten minste een diagnosenaam en diagnosedatum in.", "warning");
        return;
    }

    const url = isBestaand ? "/diagnose/update" : "/diagnose/insert";

    $.ajax({
        url: url,
        type: "POST",
        contentType: "application/json",
        dataType: "json",
        data: JSON.stringify(diagnose)
    }).done(function () {
        sessionStorage.setItem("selectedPatientID", diagnose.patient_id);
        window.location.href = "/html/patient.html?patientID=" + encodeURIComponent(diagnose.patient_id);
    }).fail(function () {
        displayAlert("diagnose_alert", "Diagnose kon niet worden opgeslagen.", "danger");
    });
}

function deleteDiagnoseFromPatient(diagnose, patientID, button) {
    const targetPatientID = patientID || getPatientIDFromDiagnoseURL();
    const diagnoseID = diagnose && diagnose.diagnose_id;
    if (!diagnoseID) return;

    const naam = diagnose && diagnose.diagnosenaam
        ? ` "${diagnose.diagnosenaam}"`
        : "";
    if (!confirm(`Weet je zeker dat je de diagnose${naam} wilt verwijderen?`)) return;

    if (button) {
        button.disabled = true;
    }

    $.ajax("/diagnose/delete/" + encodeURIComponent(diagnoseID), {
        type: "DELETE"
    })
        .done(function () {
            if (targetPatientID && document.getElementById("patientDiagnosesList")) {
                toonDiagnosesVanPatient(targetPatientID);
                showDiagnoseAlert("patient_update_alert", "Diagnose verwijderd.", "success");
            } else if (targetPatientID) {
                window.location.href = "/html/patient.html?patientID=" + encodeURIComponent(targetPatientID);
            } else {
                window.location.href = "/html/patientlijst.html";
            }
        })
        .fail(function (xhr) {
            if (button) {
                button.disabled = false;
            }
            const alertTarget = document.getElementById("patientDiagnosesList")
                ? "patient_update_alert"
                : "diagnose_alert";
            showDiagnoseAlert(
                alertTarget,
                xhr.responseText || "De diagnose kon niet worden verwijderd.",
                "danger"
            );
        });
}

function verwijderDiagnose(button) {
    const diagnoseID = document.getElementById("inputDiagnoseID")?.value;
    const patientID = document.getElementById("inputDiagnosePatientID")?.value || getPatientIDFromDiagnoseURL();
    const diagnosenaam = document.getElementById("inputDiagnosenaam")?.value;
    const deleteButton = button || document.getElementById("btnVerwijderDiagnose");

    if (!diagnoseID) return;

    deleteDiagnoseFromPatient(
        { diagnose_id: diagnoseID, diagnosenaam: diagnosenaam },
        patientID,
        deleteButton
    );
}


function toonDiagnosesVanPatient(patientID) {
    const container = document.getElementById("patientDiagnosesList");
    if (!container) return;

    $.getJSON("/diagnose/all/" + encodeURIComponent(patientID), function (result) {
        const diagnoses = Array.isArray(result.diagnose) ? result.diagnose : [];
        container.replaceChildren();

        if (diagnoses.length === 0) {
            const empty = document.createElement("li");
            empty.className = "list-group-item text-muted";
            empty.textContent = "Geen diagnoses gekoppeld aan deze patiënt.";
            container.appendChild(empty);
            return;
        }

        diagnoses.forEach(function (d) {
            const li = document.createElement("li");
            li.className = "list-group-item d-flex justify-content-between align-items-center gap-3";

            const tekst = document.createElement("div");
            const titel = document.createElement("strong");
            titel.textContent = d.diagnosenaam || ("Diagnose #" + d.diagnose_id);
            const sub = document.createElement("div");
            sub.className = "small text-muted";
            const statusTekst = d.diagnosestatus ? " · Status: " + d.diagnosestatus : "";
            const datumTekst = d.diagnosedatum ? " · Datum: " + d.diagnosedatum : "";
            sub.textContent = (d.toelichting || "") + statusTekst + datumTekst;
            tekst.append(titel, sub);

            const actions = document.createElement("div");
            actions.className = "d-flex gap-2";

            const link = document.createElement("a");
            link.className = "btn btn-sm btn-outline-secondary";
            link.href = "/html/diagnose.html?diagnoseID=" + encodeURIComponent(d.diagnose_id) + "&patientID=" + encodeURIComponent(patientID);
            link.textContent = "Bekijken / bewerken";

            const deleteButton = document.createElement("button");
            deleteButton.type = "button";
            deleteButton.className = "btn btn-sm btn-outline-danger";
            deleteButton.textContent = "Verwijderen";
            deleteButton.setAttribute("aria-label", "Verwijder diagnose " + (d.diagnosenaam || d.diagnose_id));
            deleteButton.addEventListener("click", function () {
                deleteDiagnoseFromPatient(d, patientID, deleteButton);
            });

            actions.append(link, deleteButton);
            li.append(tekst, actions);
            container.appendChild(li);
        });
    }).fail(function () {
        displayAlert("patient_update_alert", "Diagnoses van patiënt konden niet worden geladen.", "danger");
    });
}

function searchSnomedDiagnose() {
    const searchInput = document.getElementById("snomedDiagnoseSearch");
    const searchTerm = searchInput ? searchInput.value.trim() : "";
    const resultsList = document.getElementById("snomedDiagnoseResults");

    resultsList.replaceChildren();

    if (searchTerm.length < 2) {
        displayAlert("diagnose_alert", "Vul minstens twee letters in.", "warning");
        return;
    }

    $.getJSON("/snomed/symptoms", { search: searchTerm })
        .done(function (response) {
            const concepts = Array.isArray(response) ? response : (response.items || []);
            const results = concepts.map(function (concept) {
                const preferredTerm = concept.pt?.term
                    || concept.pt
                    || concept.preferredTerm
                    || concept.fsn?.term
                    || concept.fsn
                    || concept.descriptions?.find(function (description) {
                        return description.active
                            && (description.lang === "nl" || description.languageCode === "nl");
                    })?.term;

                return {
                    code: concept.conceptId || concept.code,
                    term: preferredTerm
                };
            }).filter(function (concept) {
                return concept.code && concept.term;
            });

            if (results.length === 0) {
                const empty = document.createElement("li");
                empty.className = "list-group-item text-muted";
                empty.textContent = "Geen SNOMED-resultaten gevonden.";
                resultsList.appendChild(empty);
                return;
            }

            results.forEach(function (concept) {
                const item = document.createElement("li");
                item.className = "list-group-item d-flex justify-content-between align-items-center";

                const label = document.createElement("span");
                label.textContent = concept.term + " (code: " + concept.code + ")";

                const selectButton = document.createElement("button");
                selectButton.type = "button";
                selectButton.className = "btn btn-sm";
                selectButton.textContent = "Kiezen";
                selectButton.addEventListener("click", function () {
                    stelDiagnosenaamIn(concept.term);
                    resultsList.replaceChildren();
                });

                item.append(label, selectButton);
                resultsList.appendChild(item);
            });
        })
        .fail(function () {
            displayAlert("diagnose_alert", "De SNOMED-lijst kon niet worden doorzocht.", "danger");
        });
}
