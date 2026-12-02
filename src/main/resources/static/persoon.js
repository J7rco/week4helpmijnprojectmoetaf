// Maakt een naam om te tonen, bijv. "dr. Piet van Jansen". Lege delen worden overgeslagen.
function geefPersoonNaam(persoon) {
    let naam = ""
    if (persoon.titels !== "" && persoon.titels != null) { naam += persoon.titels + " " }
    naam += (persoon.roepnaam || persoon.voornamen) + " "
    if (persoon.voorvoegsels !== "" && persoon.voorvoegsels != null) { naam += persoon.voorvoegsels + " " }
    return naam + persoon.achternaam
}

async function wijzigPersoon(persoonid, persoon) {
    const data = await hasuraVerzoek(
        `mutation WijzigPersoon($id: Int!, $wijzigingen: persoon_set_input!) {
            update_persoon_by_pk(pk_columns: {persoon_id: $id}, _set: $wijzigingen) { persoon_id }
        }`,
        { id: persoonid, wijzigingen: persoon }
    )
    return data.update_persoon_by_pk
}

async function verwijderPersoon(persoonid) {
    const data = await hasuraVerzoek(
        `mutation VerwijderPersoon($id: Int!) {
            delete_persoon_by_pk(persoon_id: $id) { persoon_id }
        }`,
        { id: naarGetalOfNull(persoonid) }
    )
    return data.delete_persoon_by_pk
}
