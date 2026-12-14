package org.examples.startcode_v2;

import javax.xml.crypto.Data;
import java.util.List;

public final class DataExtractionParameterLists {
    private DataExtractionParameterLists(){}

    public static final List<DataExtractionParameter> ZORGVERLENER_LIST = List.of(
            new DataExtractionParameter("specialisme")
    );
    public static final List<DataExtractionParameter> CONTACT_LIST = List.of(
            new DataExtractionParameter("datum_tijd", true),
            new DataExtractionParameter("contact_type"),
            new DataExtractionParameter("contact_vorm"),
            new DataExtractionParameter("aanleiding_contact"),
            new DataExtractionParameter("toelichting_reden_contact"),
            new DataExtractionParameter("soep_verslag"),
            new DataExtractionParameter("patient_persoon_id", true),
            new DataExtractionParameter("zorgverlener_persoon_id", true)
    );

    public static final List<DataExtractionParameter> BEHANDEL_COMBINATIE_LIST = List.of(
            new DataExtractionParameter("artsid", true),
            new DataExtractionParameter("patientid", true)
    );

    public static final List<DataExtractionParameter> DIAGNOSE_LIST = List.of(
            new DataExtractionParameter("diagnosenaam", true),
            new DataExtractionParameter("diagnosedatum", true),
            new DataExtractionParameter("diagnosestatus", true),
            new DataExtractionParameter("aandoening_of_gesteldheid"),
            new DataExtractionParameter("is_complicatie"),
            new DataExtractionParameter("nadere_specificatie_diagnosenaam"),
            new DataExtractionParameter("wijze_van_vaststellen"),
            new DataExtractionParameter("toelichting"),
            new DataExtractionParameter("patient_id", true),
            new DataExtractionParameter("zorgverlener_id", true)
    );

    public static final List<DataExtractionParameter> LOGIN_LIST_SHORT = List.of(
            new DataExtractionParameter("emailadres", true),
            new DataExtractionParameter("wachtwoord")
    );

    public static final List<DataExtractionParameter> LOGIN_LIST_FULL = List.of(
            new DataExtractionParameter("persoonid", true),
            new DataExtractionParameter("emailadres", true),
            new DataExtractionParameter("wachtwoord", true),
            new DataExtractionParameter("isactief", true)
    );

    public static final List<DataExtractionParameter> METING_LIST = List.of(
            new DataExtractionParameter("meetmoment", true),
            new DataExtractionParameter("type", true),
            new DataExtractionParameter("score", true),
            new DataExtractionParameter("diagnoseid"),
            new DataExtractionParameter("patientid", true)
    );

    public static final List<DataExtractionParameter> PATIENT_LIST = List.of(
            new DataExtractionParameter("gender"),
            new DataExtractionParameter("geboortedatum"),
            new DataExtractionParameter("geslacht"),
            new DataExtractionParameter("schooltype"),
            new DataExtractionParameter("schooltype_toelichting")
    );

    public static final List<DataExtractionParameter> PERSOON_LIST = List.of(
            new DataExtractionParameter("achternaam", true),
            new DataExtractionParameter("initialen"),
            new DataExtractionParameter("roepnaam", true),
            new DataExtractionParameter("titels"),
            new DataExtractionParameter("voornamen"),
            new DataExtractionParameter("voorvoegsels"),
            new DataExtractionParameter("systeemrol", true)
    );
}
