// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package steakos.ops

import spock.lang.Specification

/**
 * The classpath folder is the only Flyway source after the baseline.
 * Historical scripts may remain under db/migration at or below that baseline.
 */
class MigrationLayoutSpec extends Specification {

    def 'versions after the baseline are unique, contiguous, and byte-identical when repeated'() {
        given:
        File root = projectRoot()
        int baseline = baselineVersion(root)
        File canonical = new File(root, 'src/main/resources/db/migration')
        List<File> folders = [
                canonical,
                new File(root, 'db/migration'),
        ].findAll { it.isDirectory() }

        when:
        Map<String, List<File>> byName = [:].withDefault { [] }
        Map<Integer, List<File>> byVersion = [:].withDefault { [] }
        folders.each { File dir ->
            (dir.listFiles() ?: new File[0]).each { File file ->
                def match = file.name =~ /^V(\d+)__.+\.sql$/
                if (!match) {
                    return
                }
                byName[file.name] << file
                byVersion[(match[0][1] as int)] << file
            }
        }
        List<Integer> after = byVersion.keySet().findAll { it > baseline }.sort()
        List<String> duplicateVersions = byVersion.findAll { ver, files ->
            files.size() > 1
        }.collect { ver, files -> "V${ver} in ${files.collect { it.path }}" }
        List<String> differentCopies = byName.findAll { name, files ->
            files.size() > 1 && files.collect { new String(it.bytes.encodeHex()) }.unique().size() > 1
        }.collect { name, files -> name }
        File canonicalDir = canonical.canonicalFile
        List<Integer> missingAfterBaseline = []
        if (after) {
            ((baseline + 1)..after.max()).each { int ver ->
                boolean onClasspath = byVersion[ver]?.any { it.parentFile.canonicalFile == canonicalDir }
                if (!onClasspath) {
                    missingAfterBaseline << ver
                }
            }
        }

        then:
        canonical.isDirectory()
        duplicateVersions.empty
        differentCopies.empty
        missingAfterBaseline.empty
        after
    }

    private static File projectRoot() {
        File dir = new File(System.getProperty('user.dir') ?: '.').canonicalFile
        while (dir != null && !new File(dir, 'build.gradle').isFile()) {
            dir = dir.parentFile
        }
        assert dir != null
        dir
    }

    private static int baselineVersion(File root) {
        File yml = new File(root, 'grails-app/conf/application.yml')
        def match = yml.getText('UTF-8') =~ /(?m)^\s*baseline-version:\s*(\d+)\s*$/
        assert match.find()
        match.group(1) as int
    }
}
