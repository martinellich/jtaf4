# Use Case: Reset password

## Overview

**Use Case ID:** UC-006
**Use Case Name:** Reset password
**Primary Actor:** Visitor
**Goal:** Set a new password after forgetting the old one, so that the visitor can sign in again without help.
**Trigger:** The visitor chooses "Forgot password" on the sign-in page.
**Status:** Implemented

## Preconditions

- The visitor is not signed in.

## Main Success Scenario

1. Visitor asks to reset the password.
2. System asks for the e-mail address of the account.
3. Visitor enters the e-mail address and submits.
4. System sends an e-mail with a reset link to this address.
5. System tells the visitor that an e-mail has been sent if an account with this address exists.
6. Visitor opens the reset link from the e-mail.
7. System checks the link and asks for the new password.
8. Visitor enters the new password twice and submits.
9. System stores the new password securely and makes the link unusable.
10. System confirms the change and shows the sign-in page (UC-003).

## Alternative Flows

### A1: E-mail address missing or invalid

**Trigger:** The e-mail address is empty or not a valid address (step 3)
**Flow:**

1. System marks the field; no e-mail is sent.
2. Use case continues at step 3.

### A2: No account with this e-mail address

**Trigger:** No account exists for the e-mail address (step 4)
**Flow:**

1. System sends no e-mail.
2. System shows the same message as in step 5.
3. Use case ends.

### A3: Reset link requested again too soon

**Trigger:** A reset link was sent to this address less than 2 minutes ago (step 4)
**Flow:**

1. System sends no further e-mail. The link that was already sent stays valid.
2. Use case continues at step 5.

### A4: E-mail cannot be sent

**Trigger:** The mail server rejects the e-mail or cannot be reached (step 4)
**Flow:**

1. System tells the visitor that the e-mail could not be sent and to try again later.
2. Use case continues at step 3.

### A5: Link not valid

**Trigger:** The link is unknown, expired, already used, or replaced by a newer one (step 7 or step 9)
**Flow:**

1. System tells the visitor that the link is not valid and offers to request a new one.
2. Use case continues at step 2.

### A6: New password missing or entries differ

**Trigger:** One of the two password fields is empty, or the entries differ (step 8)
**Flow:**

1. System marks the field; the password is not changed.
2. Use case continues at step 8.

## Postconditions

### Success Postconditions

- The visitor can sign in with the new password and no longer with the old one.
- The reset link cannot be used again.
- The account is confirmed.

### Failure Postconditions

- The old password stays valid.

## Business Rules

### BR-080: No information about existing accounts

The answer to a reset request is the same whether an account exists or not. The only exception is a mail server that does not work (A4).

### BR-081: Validity of the reset link

A reset link is valid for 60 minutes and can be used once. A new link replaces the previous one.

### BR-082: Waiting time between two e-mails

At most one reset e-mail is sent to the same account within 2 minutes.

### BR-083: Reset confirms the account

Only the owner of the mailbox can open the reset link. A successful reset therefore also confirms an account that was not confirmed yet (UC-002).

### BR-084: Same rules as for the registration

The new password is entered twice (UC-001 BR-078) and stored like the first one (UC-001 BR-002). The account is found regardless of upper and lower case (UC-001 BR-001). The e-mail is sent in the language of the page (UC-001 BR-079).
