package com.mitsinsar.cdb.build.publishing;

import org.gradle.api.Project;
import org.gradle.api.publish.maven.MavenPom;
import org.gradle.api.publish.maven.MavenPublication;

final class PomSetup {
    private PomSetup() {
    }

    static void describe(MavenPublication publication, Project project) {
        MavenPom pom = publication.getPom();
        pom.getName().convention(project.provider(publication::getArtifactId));
        pom.getDescription().convention(project.provider(project::getDescription));
        pom.getUrl().set(PomFacts.PROJECT_URL);
        pom.licenses(licenses -> licenses.license(license -> {
            license.getName().set(PomFacts.LICENSE_NAME);
            license.getUrl().set(PomFacts.LICENSE_URL);
        }));
        pom.developers(developers -> developers.developer(developer -> {
            developer.getId().set(PomFacts.DEVELOPER_ID);
            developer.getName().set(PomFacts.DEVELOPER_NAME);
        }));
        pom.scm(scm -> {
            scm.getUrl().set(PomFacts.PROJECT_URL);
            scm.getConnection().set(PomFacts.SCM_CONNECTION);
            scm.getDeveloperConnection().set(PomFacts.SCM_CONNECTION);
        });
    }
}
