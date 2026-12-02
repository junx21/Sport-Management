# Sportivo · front end

React + TypeScript + Vite, organised by feature (`src/features/<area>`): pages, components and API hooks.
Shared UI in `src/components`; `src/api/schema.d.ts` is generated from `../docs/openapi.yaml`
(`npm run generate:api`) and must not be edited by hand.

Main libraries: React Router, TanStack Query (polling of the availability count, ADR-07) and
react-i18next (Spanish and English, NFR-U3). See the root README for the commands.
