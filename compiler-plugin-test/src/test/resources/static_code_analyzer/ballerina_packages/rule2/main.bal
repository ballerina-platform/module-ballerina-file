// Copyright (c) 2025 WSO2 LLC. (http://www.wso2.org)
//
// WSO2 LLC. licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
//
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerina/file;
import ballerina/io;

public function executeCommand(string fileName) returns file:Error? {
    string unsafeFilePath = "./target/" + fileName;
    file:Error? remove = file:remove(unsafeFilePath);

    return remove;
}

public function main() {
    file:Error? result = executeCommand("sample.json");
    io:println("Result: ", result);
}

public function removeArchivedReport(string name) returns file:Error? {
    return file:remove("./target/reports/production/archived/quarterly/summaries/" + name);
}
