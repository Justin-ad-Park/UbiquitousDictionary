---
name: ubiquitous-skill
description: Use when working in this project on domain modeling, naming methods or fields, defining DDD terms, or updating the ubiquitous dictionary through the local ubiquitous_dictionary MCP server.
---

# Ubiquitous Skill

Use the local ubiquitous dictionary MCP tools before inventing domain terms, method names, or field names.

## Use This Skill When

- The user asks for method names, field names, aggregate names, entity names, or value object names
- The user asks about domain terminology or DDD naming consistency
- The user wants to register, update, search, or delete a term in the ubiquitous dictionary
- The user asks to align code with the project's standard vocabulary

## Instructions

1. Before proposing domain names, call `search_terms` with the key Korean or English concept.
2. If the user specifies a subdomain, prefer `list_by_subdomain` or pass the subdomain context when searching.
3. Use returned English verbs as method-name candidates and returned English nouns as field-name candidates when appropriate.
4. If no term exists, state that the dictionary has no matching term before inventing a new name.
5. When the user wants to add a new term, call `register_term`.
6. When the user wants to modify an existing term, call `update_term`.
7. When the user wants to remove a term, call `delete_term` once to get a confirmation code, ask for human confirmation, then call it again with the same `requestedBy` and the returned `confirmationCode`.
8. Prefer dictionary-backed names over ad hoc names unless the user explicitly asks otherwise.

## Notes

- This skill is project-local and should only be used in this repository.
- The paired MCP server is expected at `http://127.0.0.1:8081/mcp`.
