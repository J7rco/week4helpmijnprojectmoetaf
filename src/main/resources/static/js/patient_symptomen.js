function getPatientID() {
    return new URLSearchParams(window.location.search).get("patientID");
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
                item.textContent = symptom.naam;
                list.appendChild(item);
            });
        })
        .fail(function () {
            displayAlert("symptom_alert", "Symptomen konden niet worden geladen.", "danger");
        });
}

function addSymptomToPatient(symptom) {
    const patientID = getPatientID();

    $.ajax("/patient/" + encodeURIComponent(patientID) + "/symptoms", {
        type: "POST",
        contentType: "application/json",
        data: JSON.stringify({
            snomedCode: symptom.code,
            term: symptom.term
        })
    })
        .done(function () {
            loadPatientSymptoms();
            displayAlert("symptom_alert", "Symptoom toegevoegd.", "success");
        })
        .fail(function () {
            displayAlert("symptom_alert", "Het symptoom kon niet worden toegevoegd.", "danger");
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
