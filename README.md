# JTAF - Track and Field

![CI](https://github.com/martinellich/jtaf4/actions/workflows/ci.yml/badge.svg)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=martinellich_jtaf4&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=martinellich_jtaf4)

## Goals

- Manage track and field competitions in a simple manner
- Up to 10 disciplines per category
- Unrestricted number of categories
- Unrestricted number of athletes
- Using IAAF formulas for points calculation: http://www.iaaf.org/about-iaaf/documents/technical#scoring-tables

## JTAF users

JTAF is used on the following competitions:

- Concours InterSection (Erlach, La Neuveville, Le Landeron, Nods, Twann) two to three competions every year
- Erlacher youth championship every year in fall

It would be a pleasure if you send me a short email, if you use JTAF at your competition. The competition will be published here.

## Background

The [Turnverein Erlach](https://tverlach.ch) is organizing competitions for children and youth for many years.

First the results have been calculated manually. Starting from 1997 with Excel and from 1999 with an Access solution.<br>
In 2005 JTAF was implemented with Java using the Eclipse RCP (Rich Client Platform) and made open source.

Over the following years JTAF was reimplemeted as a web application and completly renewed using [Vaadin](https://www.vaadin.com),
[jOOQ](https://www.jooq.org) and [Spring Boot](https://spring.io/projects/spring-boot).

## Start using it, now!

JTAF is available as Software-as-a-Service (SaaS) in the cloud! https://www.jtaf.ch

## Branches and releases

`main` is the only long-lived branch and must always be releasable.

- Changes are made on short-lived branches and merged into `main` with a pull request.
- Every green build on `main` is deployed to the test environment.
- A release is a tag on `main`, and the tag is the version of the release. To release `main` to production, open
  [Actions > Release](https://github.com/martinellich/jtaf4/actions/workflows/release.yml), choose "Run workflow" on
  `main` and select which part of the version to increase (patch, minor or major). The workflow builds the application,
  creates the tag and deploys. If the deployment fails, re-run the failed job; it keeps the version.
- Pushing a tag by hand does the same:

  ```bash
  git switch main && git pull
  git tag -a 4.15.0 -m "Release 4.15.0"
  git push origin 4.15.0
  ```

- For a hotfix while `main` has unreleased work, create a branch from the last tag, fix it there, tag that branch
  and then merge it into `main`.

The version in `pom.xml` is only a placeholder and is never changed for a release.

## License

JTAF is developed by Simon Martinelli from [Martinelli LLC](https://martinelli.ch) and is open and free software under GNU GENERAL PUBLIC LICENSE Version 2, June 1991

