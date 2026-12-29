# Use Case: Register account

## Overview

**Use Case ID:** UC-001
**Use Case Name:** Register account
**Primary Actor:** Visitor
**Goal:** Create a new JTAF account so the visitor can sign in and manage athletics data.
**Status:** Implemented

## Preconditions

- The visitor is on the registration page (`/register`).
- The visitor owns a valid e-mail address that can receive mail.

## Main Success Scenario

1. Visitor opens the registration form.
2. System displays fields for first name, last name, e-mail, password, and password confirmation.
3. Visitor fills in all required fields.
4. Visitor submits the form.
5. System hashes the password, generates a confirmation token, and stores a new unconfirmed user.
6. System assigns the user to the `USER` security group.
7. System sends a confirmation e-mail (HTML with a plain text alternative) containing a link with the token.
8. System notifies the visitor that the e-mail has been sent and navigates to the public dashboard.

## Alternative Flows

### A1: E-mail already registered

**Trigger:** Step 5 — a user with the same e-mail already exists (confirmed or not, regardless of upper and lower case).
**Flow:**

1. System rejects the request before anything is written.
2. System shows the message "A user with this email address already exists!".
3. Visitor stays on the registration form.

### A2: Required field missing or invalid

**Trigger:** Step 4 — first name, last name, e-mail, password, or password confirmation is empty, the e-mail is not a valid address, or the two passwords differ.
**Flow:**

1. System marks the invalid fields; the user is not created.
2. Visitor corrects the input and resubmits at step 4.

### A3: Confirmation e-mail cannot be sent

**Trigger:** Step 7 — the mail server rejects the e-mail or cannot be reached.
**Flow:**

1. System rolls back the registration; the user is not created.
2. System shows the message "The confirmation email could not be sent. Your account was not created. Please try again later.".
3. Visitor stays on the registration form and can resubmit at step 4.

## Postconditions

### Success Postconditions

- A new `SECURITY_USER` row exists with `confirmed = false` and a confirmation token.
- The user is linked to the `USER` group via `USER_GROUP`.
- A confirmation e-mail has been dispatched.

### Failure Postconditions

- No user is created.
- No confirmation e-mail is sent.

## Business Rules

### BR-001: Unique e-mail

E-mail addresses are unique across the whole system, regardless of upper and lower case. New addresses are stored in lower case.

### BR-002: Password storage

Passwords are stored as BCrypt hashes; the plain text is never persisted.

### BR-003: Default role

Every newly registered user receives the `USER` role. The group is created by the database migration.

### BR-078: Password confirmation

The password is entered twice. The user is only created when both entries are identical.

### BR-079: Language of the confirmation e-mail

The confirmation e-mail is sent in the language the visitor uses on the registration page (German or English).
