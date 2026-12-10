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
        .done(function (symptoms) {
            const list = document.getElementById("patientSymptoms");
            list.replaceChildren();

            symptoms.forEach(function (symptom) {
                const item = document.createElement("li");
                item.textContent = symptom.term + " (SNOMED: " + symptom.snomedCode + ")";
                list.appendChild(item);
            });
        })
        .fail(function () {
            displayAlert("symptom_alert", "Symptomen konden niet worden geladen.", "danger");
        });
}

function searchSnomedSymptoms() {
    const searchTerm = document.getElementById("snomedSearch").value.trim();

    if (!searchTerm) return;

    $.getJSON("/snomed/symptoms", { search: searchTerm })
        .done(function (results) {
            const list = document.getElementById("snomedResults");
            list.replaceChildren();

            results.forEach(function (symptom) {
                const item = document.createElement("li");
                const button = document.createElement("button");

                button.type = "button";
                button.textContent =
                    "Toevoegen: " + symptom.term + " (" + symptom.code + ")";
                button.addEventListener("click", function () {
                    addSymptomToPatient(symptom);
                });

                item.appendChild(button);
                list.appendChild(item);
            });
        })
        .fail(function () {
            displayAlert("symptom_alert", "De SNOMED-lijst kon niet worden doorzocht.", "danger");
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
        .done(function (results) {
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