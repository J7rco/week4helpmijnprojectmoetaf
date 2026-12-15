function getPatientID() {
    // gekozen patiënt uit de sessie (zie utils.js); een oude link met ?patientID= werkt ook nog
    return getParamFromURL("patientID") || getGeselecteerdePatientID();
}

function loadPatientSymptoms() {
    const patientID = getPatientID();

    if (!patientID) {
        displayAlert("symptom_alert", "Geen patiëntnummer gevonden.", "danger");
        return;
    }

    $.getJSON("/patient/" + encodeURIComponent(patientID) + "/symptoms")
        .done(function (response) {
            const list = document.getElementById("patientSymptoms");
            list.replaceChildren();

            const symptoms = response.data && response.data.symptoom;
            if (!Array.isArray(symptoms)) {
                displayAlert("symptom_alert", "De API gaf geen symptomen terug.", "danger");
                return;
            }

            symptoms.forEach(function (symptom) {
                const item = document.createElement("li");
                item.className = "list-group-item d-flex justify-content-between align-items-center gap-3";

                const name = document.createElement("span");
                name.textContent = symptom.naam;

                const deleteButton = document.createElement("button");
                deleteButton.type = "button";
                deleteButton.className = "btn btn-sm btn-outline-danger";
                deleteButton.textContent = "Verwijderen";
                deleteButton.setAttribute("aria-label", "Verwijder symptoom " + symptom.naam);
                deleteButton.addEventListener("click", function () {
                    deleteSymptomFromPatient(symptom, deleteButton);
                });

                item.append(name, deleteButton);
                list.appendChild(item);
            });
        })
        .fail(function (xhr) {
            const alert = document.createElement("div");
            alert.className = "alert alert-danger alert-dismissible";
            alert.setAttribute("role", "alert");

            const message = document.createElement("div");
            message.textContent = xhr.responseText || "Symptomen konden niet worden geladen.";
            alert.appendChild(message);

            const close = document.createElement("button");
            close.type = "button";
            close.className = "btn-close";
            close.setAttribute("data-bs-dismiss", "alert");
            close.setAttribute("aria-label", "Sluiten");
            alert.appendChild(close);
            document.getElementById("symptom_alert").appendChild(alert);
        });
}

function deleteSymptomFromPatient(symptom, button) {
    const patientID = getPatientID();
    button.disabled = true;

    $.ajax("/patient/" + encodeURIComponent(patientID) + "/symptoms/"
        + encodeURIComponent(symptom.symptoom_id), {
        type: "DELETE"
    })
        .done(function () {
            loadPatientSymptoms();
            displayAlert("symptom_alert", "Symptoom verwijderd.", "success");
        })
        .fail(function (xhr) {
            button.disabled = false;
            const alert = document.createElement("div");
            alert.className = "alert alert-danger alert-dismissible";
            alert.setAttribute("role", "alert");

            const message = document.createElement("div");
            message.textContent = xhr.responseText || "Het symptoom kon niet worden verwijderd.";
            alert.appendChild(message);

            const close = document.createElement("button");
            close.type = "button";
            close.className = "btn-close";
            close.setAttribute("data-bs-dismiss", "alert");
            close.setAttribute("aria-label", "Sluiten");
            alert.appendChild(close);
            document.getElementById("symptom_alert").appendChild(alert);
        });
}

function addSymptomToPatient(symptom) {
    const patientID = getPatientID();
    const beloop = document.getElementById("symptomCourse").value.trim();
    const ernst = document.getElementById("symptomSeverity").value.trim();

    if (!beloop || !ernst) {
        displayAlert("symptom_alert", "Vul het beloop en de ernst van het symptoom in.", "warning");
        return;
    }

    $.ajax("/patient/" + encodeURIComponent(patientID) + "/symptoms", {
        type: "POST",
        contentType: "application/json",
        data: JSON.stringify({
            snomedCode: symptom.code,
            term: symptom.term,
            beloop: beloop,
            ernst: ernst,
            toelichting: document.getElementById("symptomExplanation").value.trim()
        })
    })
        .done(function () {
            loadPatientSymptoms();
            displayAlert("symptom_alert", "Symptoom toegevoegd.", "success");
        })
        .fail(function (xhr) {
            const alert = document.createElement("div");
            alert.className = "alert alert-danger alert-dismissible";
            alert.setAttribute("role", "alert");

            const message = document.createElement("div");
            message.textContent = xhr.responseText || "Het symptoom kon niet worden toegevoegd.";
            alert.appendChild(message);

            const close = document.createElement("button");
            close.type = "button";
            close.className = "btn-close";
            close.setAttribute("data-bs-dismiss", "alert");
            close.setAttribute("aria-label", "Sluiten");
            alert.appendChild(close);
            document.getElementById("symptom_alert").appendChild(alert);
        });
}

function searchSnomedSymptoms() {
    const searchTerm = document.getElementById("snomedSearch").value.trim();
    const resultsList = document.getElementById("snomedResults");

    resultsList.replaceChildren();

    if (searchTerm.length < 2) {
        displayAlert("symptom_alert", "Vul minstens twee letters in.", "warning");
        return;
    }

    $.getJSON("/snomed/symptoms", { search: searchTerm })
        .done(function (response) {
            // Snowstorm geeft een pagina met `items` terug; accepteer ook een array
            // zodat de frontend met beide responsevormen kan werken.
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

            results.forEach(function (symptom) {
                const item = document.createElement("li");
                item.className =
                    "list-group-item d-flex justify-content-between align-items-center";

                const label = document.createElement("span");
                label.textContent = symptom.term + " (code: " + symptom.code + ")";

                const addButton = document.createElement("button");
                addButton.type = "button";
                addButton.className = "btn btn-sm";
                addButton.textContent = "Toevoegen";
                addButton.addEventListener("click", function () {
                    addSymptomToPatient(symptom);
                });

                item.append(label, addButton);
                resultsList.appendChild(item);
            });
        })
        .fail(function () {
            displayAlert(
                "symptom_alert",
                "De SNOMED-lijst kon niet worden doorzocht.",
                "danger"
            );
        });
}
