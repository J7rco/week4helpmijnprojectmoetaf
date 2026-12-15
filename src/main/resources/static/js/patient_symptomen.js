function getPatientID() {
    // gekozen patiënt uit de sessie (zie utils.js); een oude link met ?patientID= werkt ook nog
    return getParamFromURL("patientID") || getGeselecteerdePatientID();
}

function showSymptomRequestError(xhr, fallback) {
    const alert = document.createElement("div");
    alert.className = "alert alert-danger alert-dismissible";
    alert.setAttribute("role", "alert");

    const message = document.createElement("div");
    message.textContent = xhr.responseText || fallback;
    alert.appendChild(message);

    const close = document.createElement("button");
    close.type = "button";
    close.className = "btn-close";
    close.setAttribute("data-bs-dismiss", "alert");
    close.setAttribute("aria-label", "Sluiten");
    alert.appendChild(close);
    document.getElementById("symptom_alert").appendChild(alert);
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
                item.className = "list-group-item";

                const row = document.createElement("div");
                row.className = "d-flex justify-content-between align-items-start gap-3";
                const details = document.createElement("div");
                details.className = "flex-grow-1";
                const name = document.createElement("div");
                name.className = "fw-semibold";
                name.textContent = symptom.naam;

                const course = document.createElement("div");
                course.className = "small mt-1";
                course.textContent = "Beloop: " + (symptom.beloop || "-");
                const severity = document.createElement("div");
                severity.className = "small";
                severity.textContent = "Ernst: " + (symptom.ernst || "-");
                details.append(name, course, severity);
                if (symptom.toelichting) {
                    const explanation = document.createElement("div");
                    explanation.className = "small text-muted mt-1";
                    explanation.textContent = "Toelichting: " + symptom.toelichting;
                    details.appendChild(explanation);
                }

                const actions = document.createElement("div");
                actions.className = "d-flex gap-2 flex-shrink-0";
                const editButton = document.createElement("button");
                editButton.type = "button";
                editButton.className = "btn btn-sm btn-outline-primary";
                editButton.textContent = "Aanpassen";

                const deleteButton = document.createElement("button");
                deleteButton.type = "button";
                deleteButton.className = "btn btn-sm btn-outline-danger";
                deleteButton.textContent = "Verwijderen";
                deleteButton.setAttribute("aria-label", "Verwijder symptoom " + symptom.naam);
                deleteButton.addEventListener("click", function () {
                    deleteSymptomFromPatient(symptom, deleteButton);
                });

                actions.append(editButton, deleteButton);
                row.append(details, actions);

                const editor = document.createElement("form");
                editor.className = "row g-2 mt-2";
                editor.hidden = true;
                const courseField = createSymptomEditField("Beloop", "beloop", symptom.beloop, "text", true);
                const severityField = createSymptomEditField("Ernst", "ernst", symptom.ernst, "text", true);
                const explanationField = createSymptomEditField(
                    "Toelichting (optioneel)", "toelichting", symptom.toelichting, "textarea", false);
                courseField.wrapper.className = "col-md-6";
                severityField.wrapper.className = "col-md-6";
                explanationField.wrapper.className = "col-12";

                const editorActions = document.createElement("div");
                editorActions.className = "col-12 d-flex gap-2";
                const saveButton = document.createElement("button");
                saveButton.type = "submit";
                saveButton.className = "btn btn-sm btn-primary";
                saveButton.textContent = "Opslaan";
                const cancelButton = document.createElement("button");
                cancelButton.type = "button";
                cancelButton.className = "btn btn-sm btn-secondary";
                cancelButton.textContent = "Annuleren";
                cancelButton.addEventListener("click", function () {
                    editor.hidden = true;
                    editButton.focus();
                });
                editorActions.append(saveButton, cancelButton);
                editor.append(courseField.wrapper, severityField.wrapper, explanationField.wrapper, editorActions);
                editor.addEventListener("submit", function (event) {
                    event.preventDefault();
                    updateSymptomForPatient(symptom, editor, saveButton);
                });

                editButton.addEventListener("click", function () {
                    editor.hidden = !editor.hidden;
                    if (!editor.hidden) {
                        courseField.input.focus();
                    }
                });

                item.append(row, editor);
                list.appendChild(item);
            });
        })
        .fail(function (xhr) {
            showSymptomRequestError(xhr, "Symptomen konden niet worden geladen.");
        });
}

function createSymptomEditField(labelText, name, value, type, required) {
    const wrapper = document.createElement("div");
    const label = document.createElement("label");
    label.className = "form-label mb-1";
    label.textContent = labelText;

    const input = document.createElement(type === "textarea" ? "textarea" : "input");
    input.className = "form-control form-control-sm";
    input.name = name;
    if (type === "textarea") {
        input.rows = 2;
    } else {
        input.type = type;
    }
    input.value = value || "";
    input.required = required;
    input.id = "symptom-edit-" + name + "-" + Math.random().toString(36).slice(2);
    label.htmlFor = input.id;
    wrapper.append(label, input);
    return { wrapper: wrapper, input: input };
}

function updateSymptomForPatient(symptom, editor, saveButton) {
    const patientID = getPatientID();
    const changes = {
        beloop: editor.elements.namedItem("beloop").value.trim(),
        ernst: editor.elements.namedItem("ernst").value.trim(),
        toelichting: editor.elements.namedItem("toelichting").value.trim()
    };
    if (!changes.beloop || !changes.ernst) {
        displayAlert("symptom_alert", "Beloop en ernst zijn verplicht.", "warning");
        return;
    }

    saveButton.disabled = true;
    $.ajax("/patient/" + encodeURIComponent(patientID) + "/symptoms/"
        + encodeURIComponent(symptom.symptoom_id), {
        type: "PUT",
        contentType: "application/json",
        data: JSON.stringify(changes)
    })
        .done(function () {
            loadPatientSymptoms();
            displayAlert("symptom_alert", "Symptoom aangepast.", "success");
        })
        .fail(function (xhr) {
            saveButton.disabled = false;
            showSymptomRequestError(xhr, "Het symptoom kon niet worden aangepast.");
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
