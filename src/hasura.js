// Stuurt één GraphQL-verzoek naar Hasura en geeft het "data"-deel van het antwoord terug.
// Gooit een fout als het verzoek mislukt of Hasura een fout meldt.
async function hasuraVerzoek(vraag, waarden = {}) {
    const antwoord = await fetch(HASURA_INSTELLINGEN.adres, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "x-hasura-admin-secret": HASURA_INSTELLINGEN.adminGeheim
        },
        body: JSON.stringify({ query: vraag, variables: waarden })
    })

    if (!antwoord.ok) {
        throw new Error("Hasura gaf HTTP-status " + antwoord.status)
    }

    const resultaat = await antwoord.json()
    if (resultaat.errors) {
        console.error("Hasura-fout:", resultaat.errors)
        throw new Error(resultaat.errors[0].message)
    }
    return resultaat.data
}
