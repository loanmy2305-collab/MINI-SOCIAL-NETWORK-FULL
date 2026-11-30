# MiniSocial Project Documentation Index

| Scope | Entry |
|---|---|
| Spring backend | [Backend knowledge base](backend/README.md) |
| React frontend | [FE documentation index](../FE/docs/DOC_INDEX.md) |

## Design inputs

| File | Role in the project |
|---|---|
| [Database design workbook](MSN_Database_Design.xlsx) | Broader target schema; the current Flyway schema is a smaller v1 subset. |
| [API design workbook](MSN_API_Design_Consolidated_Auth_Format%20%281%29.xlsx) | Broader target API catalog; the current controllers do not implement every listed use case. |

## Documentation rules

- Runtime behavior is described from `BE/src/main` and its Flyway migrations.
- The workbooks describe the broader target, not proof that an API or table already exists.
- The explicit refresh-cookie requirement takes precedence over older body-token examples until the API workbook is reconciled.
- Backend implementation status and the staged alignment plan live in [Backend Work Tracking](backend/WorkTracking.md).
